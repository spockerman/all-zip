package br.com.all.zip.application.zipcode;

/**
 * Um endereço do CNEFE reduzido ao que a correção usa: CEP e nome completo do logradouro.
 */
public record CnefeStreetRecord(String zipCode, String street) {
}
