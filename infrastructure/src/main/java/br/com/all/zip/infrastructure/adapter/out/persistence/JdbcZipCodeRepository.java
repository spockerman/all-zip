package br.com.all.zip.infrastructure.adapter.out.persistence;

import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import br.com.all.zip.domain.zipcode.ZipCodeRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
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
