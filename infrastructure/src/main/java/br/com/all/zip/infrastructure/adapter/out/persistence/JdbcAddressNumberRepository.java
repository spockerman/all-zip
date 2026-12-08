package br.com.all.zip.infrastructure.adapter.out.persistence;

import br.com.all.zip.domain.addressnumber.AddressNumberRepository;
import br.com.all.zip.domain.addressnumber.CnefeAddress;
import br.com.all.zip.domain.addressnumber.CnefeZipCodeSummary;
import br.com.all.zip.domain.addressnumber.NumberedAddress;
import br.com.all.zip.domain.addressnumber.NumberedPoint;
import br.com.all.zip.domain.geo.Located;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;
import org.postgresql.PGConnection;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Endereços do CNEFE. A carga usa COPY numa tabela temporária e um upsert pelo id do CNEFE,
 * para aguentar dezenas de milhões de linhas.
 */
@Repository
public class JdbcAddressNumberRepository implements AddressNumberRepository {

    private static final String STAGING = """
            CREATE TEMP TABLE IF NOT EXISTS cnefe_staging (
                cnefe_id bigint, zip_code text, municipality_code text, street_type text, street_title text,
                street_name text, street_full text, number integer, number_modifier text,
                latitude double precision, longitude double precision, geo_level smallint)
            """;

    private static final String UPSERT = """
            INSERT INTO address_numbers (cnefe_id, zip_code, municipality_code, city_id, street_type, street_title,
                                         street_name, street_full, number, number_modifier, location, geo_level,
                                         imported_at)
            SELECT DISTINCT ON (s.cnefe_id)
                   s.cnefe_id, s.zip_code, s.municipality_code, c.id, s.street_type, s.street_title, s.street_name,
                   s.street_full, s.number, s.number_modifier,
                   ST_SetSRID(ST_MakePoint(s.longitude, s.latitude), 4326)::geography, s.geo_level, now()
            FROM cnefe_staging s
            LEFT JOIN cities c ON c.ibge_code = s.municipality_code
            ORDER BY s.cnefe_id
            ON CONFLICT (cnefe_id) DO UPDATE SET
                zip_code = EXCLUDED.zip_code, municipality_code = EXCLUDED.municipality_code,
                city_id = EXCLUDED.city_id, street_type = EXCLUDED.street_type, street_title = EXCLUDED.street_title,
                street_name = EXCLUDED.street_name, street_full = EXCLUDED.street_full, number = EXCLUDED.number,
                number_modifier = EXCLUDED.number_modifier, location = EXCLUDED.location,
                geo_level = EXCLUDED.geo_level, imported_at = EXCLUDED.imported_at
            """;

    private static final String CENTER = """
            SELECT ST_Y(c::geometry) AS latitude, ST_X(c::geometry) AS longitude
            FROM (SELECT ST_Centroid(ST_Collect(location::geometry))::geography AS c
                  FROM address_numbers WHERE %s) t
            WHERE c IS NOT NULL
            """;

    private final JdbcClient jdbc;
    private final JdbcTemplate template;

    public JdbcAddressNumberRepository(JdbcClient jdbc, JdbcTemplate template) {
        this.jdbc = jdbc;
        this.template = template;
    }

    @Override
    public int upsert(List<CnefeAddress> batch) {
        if (batch.isEmpty()) {
            return 0;
        }
        var csv = new StringBuilder(batch.size() * 120);
        for (var a : batch) {
            csv.append(a.cnefeId()).append(',')
                    .append(a.zipCode().digits()).append(',')
                    .append(field(a.municipalityCode())).append(',')
                    .append(field(a.streetType())).append(',')
                    .append(field(a.streetTitle())).append(',')
                    .append(field(a.streetName())).append(',')
                    .append(field(a.streetFull())).append(',')
                    .append(a.number() == null ? "" : a.number().toString()).append(',')
                    .append(field(a.numberModifier())).append(',')
                    .append(a.location().latitude().toPlainString()).append(',')
                    .append(a.location().longitude().toPlainString()).append(',')
                    .append(a.geoLevel()).append('\n');
        }
        Integer saved = template.execute((ConnectionCallback<Integer>) connection -> {
            try (var statement = connection.createStatement()) {
                statement.execute(STAGING);
                statement.execute("TRUNCATE cnefe_staging");
                connection.unwrap(PGConnection.class).getCopyAPI().copyIn(
                        "COPY cnefe_staging FROM STDIN WITH (FORMAT csv)", new StringReader(csv.toString()));
                return statement.executeUpdate(UPSERT);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
        return saved == null ? 0 : saved;
    }

    /** Campo CSV entre aspas; vazio vira NULL no COPY. */
    private static String field(String value) {
        return value == null || value.isEmpty() ? "" : '"' + value.replace("\"", "\"\"") + '"';
    }

    @Override
    public List<ZipCode> findZipCodesMissingFromBase() {
        return jdbc.sql("""
                        SELECT DISTINCT a.zip_code
                        FROM address_numbers a
                        WHERE NOT EXISTS (SELECT 1 FROM zip_codes z WHERE z.code = a.zip_code)
                        ORDER BY a.zip_code
                        """)
                .query((rs, n) -> new ZipCode(rs.getString("zip_code")))
                .list();
    }

    @Override
    public List<CnefeZipCodeSummary> summarize(Collection<ZipCode> zipCodes) {
        if (zipCodes.isEmpty()) {
            return List.of();
        }
        var codes = zipCodes.stream().map(ZipCode::digits).toList();
        Map<String, Map<String, Integer>> streets = new HashMap<>();
        jdbc.sql("""
                        SELECT zip_code, street_full, count(*) AS total
                        FROM address_numbers WHERE zip_code IN (:codes)
                        GROUP BY zip_code, street_full
                        """)
                .param("codes", codes)
                .query(rs -> {
                    streets.computeIfAbsent(rs.getString("zip_code"), k -> new HashMap<>())
                            .put(rs.getString("street_full"), rs.getInt("total"));
                });
        Map<String, Integer> cities = new HashMap<>();
        jdbc.sql("""
                        SELECT DISTINCT ON (zip_code) zip_code, city_id
                        FROM address_numbers WHERE zip_code IN (:codes) AND city_id IS NOT NULL
                        GROUP BY zip_code, city_id
                        ORDER BY zip_code, count(*) DESC, city_id
                        """)
                .param("codes", codes)
                .query(rs -> {
                    cities.put(rs.getString("zip_code"), rs.getInt("city_id"));
                });
        Map<String, GeoPoint> centers = new HashMap<>();
        jdbc.sql("""
                        SELECT zip_code, ST_Y(c) AS latitude, ST_X(c) AS longitude
                        FROM (SELECT zip_code,
                                     ST_Centroid(coalesce(ST_Collect(location::geometry) FILTER (WHERE geo_level <= 4),
                                                          ST_Collect(location::geometry))) AS c
                              FROM address_numbers WHERE zip_code IN (:codes)
                              GROUP BY zip_code) t
                        WHERE c IS NOT NULL
                        """)
                .param("codes", codes)
                .query(rs -> {
                    centers.put(rs.getString("zip_code"), point(rs, 0));
                });
        return codes.stream().map(code -> new CnefeZipCodeSummary(new ZipCode(code), cities.get(code),
                streets.getOrDefault(code, Map.of()), centers.get(code))).toList();
    }

    @Override
    public Optional<GeoPoint> findBuilding(ZipCode zipCode, int number) {
        return jdbc.sql(CENTER.formatted("zip_code = :zip AND number = :number AND geo_level <= 3"))
                .param("zip", zipCode.digits())
                .param("number", number)
                .query(JdbcAddressNumberRepository::point)
                .optional();
    }

    @Override
    public Neighbors findNeighbors(ZipCode zipCode, int number) {
        var lower = neighbor(zipCode, number, "number < :number", "number DESC");
        var upper = neighbor(zipCode, number, "number > :number", "number ASC");
        return new Neighbors(lower, upper);
    }

    private Optional<NumberedPoint> neighbor(ZipCode zipCode, int number, String side, String order) {
        return jdbc.sql("""
                        SELECT number, ST_Y(c::geometry) AS latitude, ST_X(c::geometry) AS longitude
                        FROM (SELECT number, ST_Centroid(ST_Collect(location::geometry))::geography AS c
                              FROM address_numbers
                              WHERE zip_code = :zip AND geo_level <= 3 AND number %% 2 = :parity AND %s
                              GROUP BY number
                              ORDER BY %s
                              LIMIT 1) t
                        """.formatted(side, order))
                .param("zip", zipCode.digits())
                .param("number", number)
                .param("parity", number % 2)
                .query((rs, n) -> new NumberedPoint(rs.getInt("number"), point(rs, n)))
                .optional();
    }

    @Override
    public Optional<GeoPoint> findZipCodeCenter(ZipCode zipCode) {
        return jdbc.sql(CENTER.formatted("zip_code = :zip AND geo_level <= 4"))
                .param("zip", zipCode.digits())
                .query(JdbcAddressNumberRepository::point)
                .optional();
    }

    @Override
    public Optional<Located<NumberedAddress>> findNearest(GeoPoint point, int maxDistanceMeters) {
        var target = JdbcZipCodeRepository.POINT;
        return jdbc.sql("""
                        SELECT a.zip_code, a.number, a.number_modifier, a.geo_level,
                               ST_Y(a.location::geometry) AS latitude, ST_X(a.location::geometry) AS longitude,
                               ST_Distance(a.location, %s) AS distance_m
                        FROM address_numbers a
                        WHERE a.number IS NOT NULL
                          AND ST_DWithin(a.location, %s, :max)
                          AND EXISTS (SELECT 1 FROM zip_codes z WHERE z.code = a.zip_code)
                        ORDER BY a.location <-> %s, a.id
                        LIMIT 1
                        """.formatted(target, target, target))
                .param("lat", point.latitude())
                .param("lon", point.longitude())
                .param("max", maxDistanceMeters)
                .query((rs, n) -> new Located<>(new NumberedAddress(new ZipCode(rs.getString("zip_code")),
                        rs.getInt("number"), rs.getString("number_modifier"), point(rs, n), rs.getInt("geo_level")),
                        rs.getDouble("distance_m")))
                .optional();
    }

    private static GeoPoint point(ResultSet rs, int rowNum) throws SQLException {
        return new GeoPoint(BigDecimal.valueOf(rs.getDouble("latitude")).setScale(7, java.math.RoundingMode.HALF_UP),
                BigDecimal.valueOf(rs.getDouble("longitude")).setScale(7, java.math.RoundingMode.HALF_UP));
    }
}
