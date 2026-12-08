package br.com.all.zip.application.zipcode;

/**
 * @param zipCodesInFile CEPs distintos lidos do CNEFE
 * @param notInBase      CEPs do CNEFE que não existem na base
 * @param alreadyFixed   CEPs que já tinham logradouro de outra fonte
 * @param confirmed      logradouro da carga igual ao do CNEFE
 * @param fixed          logradouro cortado e completado pelo CNEFE
 * @param noMatch        nenhum nome do CNEFE bate com o da carga
 */
public record StreetRepairReport(long zipCodesInFile, long notInBase, long alreadyFixed,
                                 long confirmed, long fixed, long noMatch) {
}
