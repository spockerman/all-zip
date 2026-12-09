package br.com.all.zip.domain.zipcode;

/**
 * Endereço de um CEP. Imutável: alterações devolvem uma nova instância.
 *
 * @param street       logradouro, sem o trecho dos Correios ("lado par", "de 575 a 803")
 * @param streetDetail trecho dos Correios, quando existe
 * @param location     coordenada do CEP, ou {@code null}
 */
public record ZipCodeAddress(
        Integer id,
        ZipCode zipCode,
        String street,
        String streetDetail,
        DataSource streetSource,
        District district,
        CityRef city,
        StateRef state,
        GeoPoint location,
        DataSource locationSource,
        Integer ddd
) {

    public ZipCodeAddress {
        if (zipCode == null) {
            throw new IllegalArgumentException("Zip code is required");
        }
        if (streetSource == null) {
            throw new IllegalArgumentException("Street source is required");
        }
        if (city == null) {
            throw new IllegalArgumentException("City is required");
        }
        if ((location == null) != (locationSource == null)) {
            throw new IllegalArgumentException("Location and location source go together");
        }
    }

    /**
     * CEP suspeito: fora da faixa de CEP da UF da cidade (ver {@link StateZipCodeRanges}). Continua na base;
     * quem consome decide se avisa o usuário.
     */
    public boolean suspect() {
        return state != null && StateZipCodeRanges.isOutOfRange(state.initials(), zipCode);
    }

    public ZipCodeAddress withStreet(String newStreet, String newDetail, DataSource source) {
        return new ZipCodeAddress(id, zipCode, newStreet, newDetail, source, district, city, state,
                location, locationSource, ddd);
    }

    public record District(Integer id, String name) {
    }

    public record CityRef(Integer id, String ibgeCode, String name) {
    }

    public record StateRef(Integer id, String ibgeCode, String initials, String name) {
    }
}
