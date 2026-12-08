package br.com.all.zip.application.addressnumber;

/**
 * @param saved      endereços gravados ou atualizados
 * @param atBuilding dos gravados, quantos têm ponto do próprio imóvel (níveis 1 a 3)
 * @param withNumber dos gravados, quantos têm número
 */
public record CnefeAddressImportReport(long saved, long atBuilding, long withNumber) {
}
