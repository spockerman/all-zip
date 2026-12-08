package br.com.all.zip.domain.zipcode;

public class ZipCodeNotFoundException extends RuntimeException {
    public ZipCodeNotFoundException(ZipCode zipCode) {
        super("Zip code " + zipCode.formatted() + " not found.");
    }
}
