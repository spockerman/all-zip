package br.com.all.zip.infrastructure.adapter.out.persistence;

import br.com.all.zip.domain.addresspoint.AddressPoint;
import br.com.all.zip.domain.addresspoint.AddressPointRepository;
import br.com.all.zip.domain.addresspoint.NewAddressPoint;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;

@Repository
public class JdbcAddressPointRepository implements AddressPointRepository {

    private static final String SELECT = """
            SELECT p.id, p.zip_code_id, z.code, p.number, p.complement, p.reference_note, p.source_system,
                   p.created_at, p.updated_at, p.location IS NOT NULL AS has_location,
                   ST_Y(p.location::geometry) AS latitude, ST_X(p.location::geometry) AS longitude
            FROM address_points p
            JOIN zip_codes z ON z.id = p.zip_code_id
            """;

    private final JdbcClient jdbc;

    public JdbcAddressPointRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public AddressPoint save(Integer zipCodeId, NewAddressPoint point) {
        var id = jdbc.sql("""
                        INSERT INTO address_points (zip_code_id, number, complement, reference_note, location,
                                                    source_system)
                        VALUES (:zipCodeId, :number, :complement, :referenceNote,
                                %s, :sourceSystem)
                        RETURNING id
                        """.formatted(JdbcZipCodeRepository.POINT))
                .param("zipCodeId", zipCodeId)
                .param("number", point.number())
                .param("complement", point.complement())
                .param("referenceNote", point.referenceNote())
                .param("lat", point.location().latitude())
                .param("lon", point.location().longitude())
                .param("sourceSystem", point.sourceSystem())
                .query(Long.class)
                .single();
        return jdbc.sql(SELECT + " WHERE p.id = :id").param("id", id).query(JdbcAddressPointRepository::map).single();
    }

    @Override
    public List<AddressPoint> findByZipCode(ZipCode zipCode, String number) {
        var sql = SELECT + " WHERE z.code = :code"
                + (number == null ? "" : " AND p.number_norm = lower(btrim(:number))")
                + " ORDER BY p.number_norm, p.complement_norm, p.id";
        var statement = jdbc.sql(sql).param("code", zipCode.digits());
        if (number != null) {
            statement = statement.param("number", number);
        }
        return statement.query(JdbcAddressPointRepository::map).list();
    }

    private static AddressPoint map(ResultSet rs, int rowNum) throws SQLException {
        GeoPoint location = rs.getBoolean("has_location")
                ? new GeoPoint(BigDecimal.valueOf(rs.getDouble("latitude")), BigDecimal.valueOf(rs.getDouble("longitude")))
                : null;
        return new AddressPoint(rs.getLong("id"), rs.getInt("zip_code_id"), new ZipCode(rs.getString("code")),
                rs.getString("number"), rs.getString("complement"), rs.getString("reference_note"), location,
                rs.getString("source_system"),
                rs.getObject("created_at", OffsetDateTime.class).toInstant(),
                rs.getObject("updated_at", OffsetDateTime.class).toInstant());
    }
}
