package br.com.all.zip.application.geocoding.port.in;

import br.com.all.zip.domain.addressnumber.GeocodedAddress;
import br.com.all.zip.domain.zipcode.GeoPoint;

public interface ReverseGeocodeUseCase {
    GeocodedAddress reverse(GeoPoint point);
}
