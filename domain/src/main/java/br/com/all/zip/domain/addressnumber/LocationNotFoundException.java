package br.com.all.zip.domain.addressnumber;

import br.com.all.zip.domain.zipcode.ZipCode;

public class LocationNotFoundException extends RuntimeException {

    public LocationNotFoundException(ZipCode zipCode) {
        super("No coordinate known for zip code " + zipCode.formatted() + ".");
    }
}
