package br.com.all.zip.domain.zipcode;

/**
 * CEP com 8 dígitos. Aceita a entrada com ou sem hífen e pontos.
 */
public record ZipCode(String digits) {

    public ZipCode {
        if (digits == null || !digits.matches("\\d{8}")) {
            throw new InvalidZipCodeException(digits);
        }
    }

    public static ZipCode of(String raw) {
        if (raw == null) {
            throw new InvalidZipCodeException(null);
        }
        var trimmed = raw.trim();
        if (!trimmed.matches("[0-9.\\-\\s]+")) {
            throw new InvalidZipCodeException(raw);
        }
        var digits = trimmed.replaceAll("\\D", "");
        if (digits.length() != 8) {
            throw new InvalidZipCodeException(raw);
        }
        return new ZipCode(digits);
    }

    /** Formato dos Correios: 00000-000. */
    public String formatted() {
        return digits.substring(0, 5) + "-" + digits.substring(5);
    }

    @Override
    public String toString() {
        return formatted();
    }
}
