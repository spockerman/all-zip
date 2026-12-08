package br.com.all.zip.application.zipcode;

/**
 * @param checked  CEPs consultados
 * @param updated  logradouro trocado pelo do ViaCEP
 * @param confirmed logradouro igual ao do ViaCEP (passa a constar como conferido pelo ViaCEP)
 * @param unknown  CEP que o ViaCEP não conhece
 * @param failed   ViaCEP sem resposta
 */
public record ViaCepBatchReport(int checked, int updated, int confirmed, int unknown, int failed) {
}
