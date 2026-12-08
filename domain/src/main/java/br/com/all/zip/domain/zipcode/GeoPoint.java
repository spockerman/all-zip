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

    private static final double EARTH_RADIUS_METERS = 6_371_008.8;

    /** Distância aproximada em metros (fórmula de haversine, Terra esférica). */
    public double distanceMeters(GeoPoint other) {
        double lat1 = Math.toRadians(latitude.doubleValue());
        double lat2 = Math.toRadians(other.latitude.doubleValue());
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(other.longitude.doubleValue() - longitude.doubleValue());
        double h = Math.pow(Math.sin(dLat / 2), 2) + Math.cos(lat1) * Math.cos(lat2) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1, Math.sqrt(h)));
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
