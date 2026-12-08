package br.com.all.zip.domain.addresspoint;

import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;

/**
 * Dados de um ponto a gravar. Número e coordenada são obrigatórios; os textos são aparados e
 * os vazios viram nulos.
 */
public record NewAddressPoint(ZipCode zipCode, String number, String complement, String referenceNote,
                              GeoPoint location, String sourceSystem) {

    public static final int MAX_NUMBER = 20;
    public static final int MAX_COMPLEMENT = 80;
    public static final int MAX_REFERENCE_NOTE = 120;
    public static final int MAX_SOURCE_SYSTEM = 60;

    public NewAddressPoint {
        if (zipCode == null) {
            throw new IllegalArgumentException("Zip code is required");
        }
        if (location == null) {
            throw new IllegalArgumentException("Location (latitude and longitude) is required");
        }
        number = clean(number, "number", MAX_NUMBER);
        if (number == null) {
            throw new IllegalArgumentException("Number is required");
        }
        complement = clean(complement, "complement", MAX_COMPLEMENT);
        referenceNote = clean(referenceNote, "referenceNote", MAX_REFERENCE_NOTE);
        sourceSystem = clean(sourceSystem, "sourceSystem", MAX_SOURCE_SYSTEM);
    }

    private static String clean(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        var stripped = value.strip();
        if (stripped.length() > max) {
            throw new IllegalArgumentException(field + " must have at most " + max + " characters");
        }
        return stripped;
    }
}
