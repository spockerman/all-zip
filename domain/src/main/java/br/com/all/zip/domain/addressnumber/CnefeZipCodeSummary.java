package br.com.all.zip.domain.addressnumber;

import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;

import java.util.Map;

/**
 * Resumo dos endereços do CNEFE de um CEP, para criar o CEP na base quando ele não existe.
 *
 * @param cityId  cidade mais frequente entre os endereços (ligada pelo código IBGE); nula se nenhuma
 * @param streets logradouros completos com a quantidade de endereços de cada um
 * @param center  centro dos endereços (níveis 1 a 4; se não houver, todos)
 */
public record CnefeZipCodeSummary(ZipCode zipCode, Integer cityId, Map<String, Integer> streets, GeoPoint center) {

    public CnefeZipCodeSummary {
        streets = streets == null ? Map.of() : Map.copyOf(streets);
    }
}
