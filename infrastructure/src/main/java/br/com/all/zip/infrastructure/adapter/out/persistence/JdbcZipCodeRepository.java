package br.com.all.zip.infrastructure.adapter.out.persistence;

import br.com.all.zip.domain.geo.Located;
import br.com.all.zip.domain.geo.NearbyQuery;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;
import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.NewZipCode;
import br.com.all.zip.domain.zipcode.StreetQuery;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import br.com.all.zip.domain.zipcode.ZipCodeRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcZipCodeRepository implements ZipCodeRepository {

    private static final String SELECT = """
            SELECT z.id, z.code, z.street, z.street_detail, z.street_source, z.ddd, z.location_source,
                   ST_Y(z.location::geometry) AS latitude, ST_X(z.location::geometry) AS longitude,
                   d.id AS district_id, d.name AS district_name,
                   c.id AS city_id, c.ibge_code AS city_ibge_code, c.name AS city_name,
                   s.id AS state_id, s.ibge_code AS state_ibge_code, s.initials AS state_initials,
                   s.name AS state_name
            FROM zip_codes z
            JOIN cities c ON c.id = z.city_id
            LEFT JOIN states s ON s.id = c.state_id
            LEFT JOIN districts d ON d.id = z.district_id
            """;

    /** Ponto pedido, nos parâmetros :lat e :lon. */
    static final String POINT = "ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography";

    private static final String SELECT_WITH_DISTANCE = SELECT.replace("\nFROM zip_codes z",
            ",\n       ST_Distance(z.location, " + POINT + ") AS distance_m\nFROM zip_codes z");

    private final JdbcClient jdbc;

    public JdbcZipCodeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ZipCodeAddress> findByZipCode(ZipCode zipCode) {
        return jdbc.sql(SELECT + " WHERE z.code = :code")
                .param("code", zipCode.digits())
                .query(JdbcZipCodeRepository::map)
                .optional();
    }

    @Override
    public List<ZipCodeAddress> findByZipCodes(Collection<ZipCode> zipCodes) {
        if (zipCodes.isEmpty()) {
            return List.of();
        }
        return jdbc.sql(SELECT + " WHERE z.code IN (:codes)")
                .param("codes", zipCodes.stream().map(ZipCode::digits).toList())
                .query(JdbcZipCodeRepository::map)
                .list();
    }

    @Override
    public List<ZipCode> findZipCodesByStreetSource(DataSource source, int limit) {
        return jdbc.sql("SELECT code FROM zip_codes WHERE street_source = :source ORDER BY code LIMIT :limit")
                .param("source", source.name())
                .param("limit", limit)
                .query((rs, n) -> new ZipCode(rs.getString("code")))
                .list();
    }

    @Override
    public void updateStreet(Integer id, String street, String streetDetail, DataSource source) {
        jdbc.sql("""
                        UPDATE zip_codes
                        SET street = :street, street_detail = :detail, street_source = :source, updated_at = now()
                        WHERE id = :id
                        """)
                .param("street", street)
                .param("detail", streetDetail)
                .param("source", source.name())
                .param("id", id)
                .update();
    }

    @Override
    public int insertNew(List<NewZipCode> zipCodes) {
        int created = 0;
        for (var zipCode : zipCodes) {
            created += jdbc.sql("""
                            INSERT INTO zip_codes (code, street, street_source, city_id, ddd, location, location_source)
                            VALUES (:code, :street, :source, :cityId,
                                    (SELECT ddd FROM zip_codes WHERE city_id = :cityId AND ddd IS NOT NULL
                                     GROUP BY ddd ORDER BY count(*) DESC, ddd LIMIT 1),
                                    %s, :source)
                            ON CONFLICT (code) DO NOTHING
                            """.formatted(POINT))
                    .param("code", zipCode.zipCode().digits())
                    .param("street", zipCode.street().length() > 255 ? zipCode.street().substring(0, 255)
                            : zipCode.street())
                    .param("source", zipCode.source().name())
                    .param("cityId", zipCode.cityId())
                    .param("lat", zipCode.location().latitude())
                    .param("lon", zipCode.location().longitude())
                    .update();
        }
        return created;
    }

    @Override
    public PageResult<ZipCodeAddress> searchStreets(StreetQuery query, PageQuery page) {
        var conditions = new ArrayList<String>();
        Map<String, Object> params = new LinkedHashMap<>();
        for (int i = 0; i < query.terms().size(); i++) {
            conditions.add("search_text(z.street) LIKE :t" + i);
            params.put("t" + i, "%" + query.terms().get(i) + "%");
        }
        if (query.cityId() != null) {
            conditions.add("z.city_id = :cityId");
            params.put("cityId", query.cityId());
        }
        var where = " WHERE " + String.join(" AND ", conditions);
        var total = jdbc.sql("SELECT count(*) FROM zip_codes z" + where).params(params).query(Long.class).single();
        var items = jdbc.sql(SELECT + where
                        + " ORDER BY similarity(search_text(z.street), :text) DESC, z.street, z.code"
                        + " LIMIT :limit OFFSET :offset")
                .params(params)
                .param("text", String.join(" ", query.terms()))
                .param("limit", page.size())
                .param("offset", page.offset())
                .query(JdbcZipCodeRepository::map)
                .list();
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    @Override
    public Optional<Located<ZipCodeAddress>> findNearest(GeoPoint point, int maxDistanceMeters) {
        return jdbc.sql(SELECT_WITH_DISTANCE + """

                         WHERE z.location IS NOT NULL AND ST_DWithin(z.location, %s, :max)
                         ORDER BY z.location <-> %s, z.code
                         LIMIT 1""".formatted(POINT, POINT))
                .param("lat", point.latitude())
                .param("lon", point.longitude())
                .param("max", maxDistanceMeters)
                .query(JdbcZipCodeRepository::mapLocated)
                .optional();
    }

    @Override
    public PageResult<Located<ZipCodeAddress>> findNearby(NearbyQuery query, PageQuery page) {
        var where = " WHERE z.location IS NOT NULL AND ST_DWithin(z.location, " + POINT + ", :radius)";
        var center = query.center();
        var total = jdbc.sql("SELECT count(*) FROM zip_codes z" + where)
                .param("lat", center.latitude())
                .param("lon", center.longitude())
                .param("radius", query.radiusMeters())
                .query(Long.class).single();
        var items = jdbc.sql(SELECT_WITH_DISTANCE + where + " ORDER BY distance_m, z.code LIMIT :limit OFFSET :offset")
                .param("lat", center.latitude())
                .param("lon", center.longitude())
                .param("radius", query.radiusMeters())
                .param("limit", page.size())
                .param("offset", page.offset())
                .query(JdbcZipCodeRepository::mapLocated)
                .list();
        return new PageResult<>(items, page.page(), page.size(), total);
    }

    private static Located<ZipCodeAddress> mapLocated(ResultSet rs, int rowNum) throws SQLException {
        return new Located<>(map(rs, rowNum), rs.getDouble("distance_m"));
    }

    private static ZipCodeAddress map(ResultSet rs, int rowNum) throws SQLException {
        var districtId = (Integer) rs.getObject("district_id");
        var stateId = (Integer) rs.getObject("state_id");
        var locationSource = rs.getString("location_source");
        GeoPoint location = null;
        if (locationSource != null) {
            location = new GeoPoint(BigDecimal.valueOf(rs.getDouble("latitude")),
                    BigDecimal.valueOf(rs.getDouble("longitude")));
        }
        return new ZipCodeAddress(
                rs.getInt("id"),
                new ZipCode(rs.getString("code")),
                rs.getString("street"),
                rs.getString("street_detail"),
                DataSource.valueOf(rs.getString("street_source")),
                districtId == null ? null : new ZipCodeAddress.District(districtId, rs.getString("district_name")),
                new ZipCodeAddress.CityRef(rs.getInt("city_id"), trim(rs.getString("city_ibge_code")),
                        rs.getString("city_name")),
                stateId == null ? null : new ZipCodeAddress.StateRef(stateId, trim(rs.getString("state_ibge_code")),
                        rs.getString("state_initials"), rs.getString("state_name")),
                location,
                locationSource == null ? null : DataSource.valueOf(locationSource),
                (Integer) rs.getObject("ddd", Integer.class));
    }

    static String trim(String value) {
        return value == null ? null : value.strip();
    }
}
