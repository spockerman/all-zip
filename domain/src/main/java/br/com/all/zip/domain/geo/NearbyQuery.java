package br.com.all.zip.domain.geo;

import br.com.all.zip.domain.zipcode.GeoPoint;

/**
 * Busca por proximidade: centro e raio em metros.
 */
public record NearbyQuery(GeoPoint center, int radiusMeters) {

    public static final int MAX_RADIUS_METERS = 5_000;

    public NearbyQuery {
        if (center == null) {
            throw new IllegalArgumentException("Latitude and longitude are required");
        }
        if (radiusMeters < 1 || radiusMeters > MAX_RADIUS_METERS) {
            throw new IllegalArgumentException("Radius must be between 1 and " + MAX_RADIUS_METERS + " meters");
        }
    }
}
