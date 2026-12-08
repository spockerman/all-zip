package br.com.all.zip.domain.addressnumber;

import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.LocationPrecision;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;

/**
 * Resultado da geocodificação ou da reversa: o CEP, o número (quando houver), o ponto e a
 * precisão com que ele foi obtido. distanceMeters só vale na reversa.
 */
public record GeocodedAddress(ZipCodeAddress address, String number, GeoPoint location,
                              LocationPrecision precision, Double distanceMeters) {
}
