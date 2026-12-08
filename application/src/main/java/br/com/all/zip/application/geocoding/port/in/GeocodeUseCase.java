package br.com.all.zip.application.geocoding.port.in;

import br.com.all.zip.domain.addressnumber.GeocodedAddress;

public interface GeocodeUseCase {
    /** Coordenada do CEP e número; sem número, a melhor coordenada do CEP. */
    GeocodedAddress geocode(String rawZipCode, String number);
}
