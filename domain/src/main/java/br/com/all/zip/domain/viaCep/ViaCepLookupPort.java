package br.com.all.zip.domain.viaCep;

import br.com.all.zip.domain.zipcode.ZipCode;

import java.util.Optional;

public interface ViaCepLookupPort {

    /**
     * @return o endereço do ViaCEP, ou vazio se o ViaCEP não conhece o CEP
     * @throws ViaCepUnavailableException se o ViaCEP não respondeu
     */
    Optional<ViaCepAddress> findByZipCode(ZipCode zipCode);
}
