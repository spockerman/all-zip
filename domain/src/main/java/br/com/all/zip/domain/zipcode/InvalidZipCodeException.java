package br.com.all.zip.domain.zipcode;

public class InvalidZipCodeException extends RuntimeException {
    public InvalidZipCodeException(String value) {
        super("Invalid zip code: " + value + ". Expected 8 digits, with or without hyphen.");
    }
}
