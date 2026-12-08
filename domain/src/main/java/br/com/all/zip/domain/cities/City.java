package br.com.all.zip.domain.cities;

/**
 * Cidade ou localidade da base. Só municípios têm código IBGE.
 */
public record City(Integer id, String name, String slug, String ibgeCode,
                   Integer stateId, String stateName, String stateInitials) {
}
