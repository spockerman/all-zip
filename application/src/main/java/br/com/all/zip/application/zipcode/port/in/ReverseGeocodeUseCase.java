package br.com.all.zip.application.zipcode.port.in;

import br.com.all.zip.domain.geo.Located;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;

public interface ReverseGeocodeUseCase {
    Located<ZipCodeAddress> reverse(GeoPoint point);
}
