package br.com.all.zip.application.addressnumber;

/**
 * @param missing     CEPs do CNEFE que não existiam na base
 * @param created     CEPs criados
 * @param withoutCity não criados: nenhum endereço do CEP tem cidade ligada pelo código IBGE
 * @param withoutStreet não criados: nenhum endereço do CEP tem logradouro
 */
public record NewZipCodesReport(long missing, long created, long withoutCity, long withoutStreet) {
}
