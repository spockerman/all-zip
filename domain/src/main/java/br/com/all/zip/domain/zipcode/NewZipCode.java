package br.com.all.zip.domain.zipcode;

/**
 * CEP criado a partir de outra fonte (hoje, o CNEFE), sem bairro: o CNEFE não informa o bairro.
 */
public record NewZipCode(ZipCode zipCode, String street, int cityId, GeoPoint location, DataSource source) {

    public NewZipCode {
        if (zipCode == null || street == null || street.isBlank() || location == null || source == null) {
            throw new IllegalArgumentException("zip code, street, location and source are required");
        }
    }
}
