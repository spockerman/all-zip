package br.com.all.zip.infrastructure.adapter.out.persistence;

import br.com.all.zip.domain.AddressPoint.AddressPoint;
import br.com.all.zip.domain.AddressPoint.AddressPointRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Date;

@Repository
public class JdbcAddressPointRepository implements AddressPointRepository {

    private final JdbcClient jdbc;

    public JdbcAddressPointRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(AddressPoint point) {
        jdbc.sql("""
                        INSERT INTO address_points (zip_code_id, number, complement, reference_note, postal_code,
                                                    latitude, longitude, created_at, updated_at)
                        VALUES (:zipCodeId, :number, :complement, :referenceNote, :postalCode,
                                :latitude, :longitude, :createdAt, :updatedAt)
                        """)
                .param("zipCodeId", point.getAddressId())
                .param("number", point.getNumber())
                .param("complement", point.getComplement())
                .param("referenceNote", point.getReferenceNote())
                .param("postalCode", point.getPostalCode())
                .param("latitude", decimal(point.getLatitude()))
                .param("longitude", decimal(point.getLongitude()))
                .param("createdAt", timestamp(point.getCreatedAt()))
                .param("updatedAt", timestamp(point.getUpdatedAt()))
                .update();
    }

    private static BigDecimal decimal(String value) {
        return value == null || value.isBlank() ? null : new BigDecimal(value.strip());
    }

    private static OffsetDateTime timestamp(Date date) {
        return (date == null ? new Date() : date).toInstant().atOffset(ZoneOffset.UTC);
    }
}
