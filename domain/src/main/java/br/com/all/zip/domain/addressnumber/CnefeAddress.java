package br.com.all.zip.domain.addressnumber;

import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;

import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Um endereço do CNEFE 2022 (IBGE), com a coordenada do imóvel.
 *
 * @param cnefeId          COD_UNICO_ENDERECO
 * @param municipalityCode COD_MUNICIPIO (7 dígitos, código IBGE)
 * @param number           NUM_ENDERECO; nulo quando o endereço não tem número
 * @param geoLevel         NV_GEO_COORD: 1 original, 2 modificada, 3 estimada, 4 face de quadra,
 *                         5 localidade, 6 setor censitário
 */
public record CnefeAddress(long cnefeId, ZipCode zipCode, String municipalityCode, String streetType,
                           String streetTitle, String streetName, Integer number, String numberModifier,
                           GeoPoint location, int geoLevel) {

    public CnefeAddress {
        Objects.requireNonNull(zipCode, "zipCode");
        Objects.requireNonNull(location, "location");
        if (geoLevel < 1 || geoLevel > 6) {
            throw new IllegalArgumentException("Geo level must be between 1 and 6: " + geoLevel);
        }
        if (number != null && number <= 0) {
            number = null;
        }
    }

    /** Tipo, título e nome do logradouro, como o CNEFE publica (ex.: "RUA PRESIDENTE VARGAS"). */
    public String streetFull() {
        return Stream.of(streetType, streetTitle, streetName)
                .filter(v -> v != null && !v.isBlank())
                .map(String::strip)
                .collect(Collectors.joining(" "));
    }

    /** Níveis 1 a 3 são coordenadas do próprio imóvel; 4 a 6 são aproximações. */
    public boolean atBuilding() {
        return geoLevel <= 3;
    }
}
