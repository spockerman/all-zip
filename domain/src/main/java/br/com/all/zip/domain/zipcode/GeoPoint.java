package br.com.all.zip.domain.zipcode;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Ponto geográfico em WGS 84 (graus decimais).
 */
public record GeoPoint(BigDecimal latitude, BigDecimal longitude) {

    private static final BigDecimal MAX_LATITUDE = BigDecimal.valueOf(90);
    private static final BigDecimal MAX_LONGITUDE = BigDecimal.valueOf(180);

    public GeoPoint {
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Latitude and longitude are required");
        }
        if (latitude.abs().compareTo(MAX_LATITUDE) > 0) {
            throw new IllegalArgumentException("Latitude out of range: " + latitude);
        }
        if (longitude.abs().compareTo(MAX_LONGITUDE) > 0) {
            throw new IllegalArgumentException("Longitude out of range: " + longitude);
        }
    }

    public static GeoPoint of(double latitude, double longitude) {
        return new GeoPoint(BigDecimal.valueOf(latitude), BigDecimal.valueOf(longitude));
    }

    /** Lê texto no formato da carga antiga; vazio ou inválido vira ausência de ponto. */
    public static Optional<GeoPoint> parse(String latitude, String longitude) {
        try {
            if (latitude == null || longitude == null || latitude.isBlank() || longitude.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new GeoPoint(new BigDecimal(latitude.trim()), new BigDecimal(longitude.trim())));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
