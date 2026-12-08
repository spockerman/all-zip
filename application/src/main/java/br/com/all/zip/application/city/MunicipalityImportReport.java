package br.com.all.zip.application.city;

import java.util.List;

/**
 * @param municipalities           municípios na lista do IBGE
 * @param matched                  cidades da base ligadas a um município
 * @param municipalitiesWithoutCity municípios do IBGE sem cidade correspondente na base (nome e UF)
 */
public record MunicipalityImportReport(int municipalities, int matched, List<String> municipalitiesWithoutCity) {
}
