package br.com.all.zip.application.city.port.in;

import br.com.all.zip.application.city.MunicipalityImportReport;

public interface ImportMunicipalityCodesUseCase {
    /** Preenche o código IBGE das cidades que são municípios, pela lista oficial do IBGE. */
    MunicipalityImportReport importCodes();
}
