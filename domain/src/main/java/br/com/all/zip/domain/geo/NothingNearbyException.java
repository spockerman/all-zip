package br.com.all.zip.domain.geo;

import br.com.all.zip.domain.zipcode.GeoPoint;

public class NothingNearbyException extends RuntimeException {

    public NothingNearbyException(GeoPoint point, int maxDistanceMeters) {
        super("No address within " + maxDistanceMeters + " m of " + point.latitude() + ", " + point.longitude() + ".");
    }
}
