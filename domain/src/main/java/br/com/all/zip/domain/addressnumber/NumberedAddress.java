package br.com.all.zip.domain.addressnumber;

import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;

/** Endereço do CNEFE devolvido pela reversa. */
public record NumberedAddress(ZipCode zipCode, Integer number, String numberModifier, GeoPoint location,
                              int geoLevel) {
}
