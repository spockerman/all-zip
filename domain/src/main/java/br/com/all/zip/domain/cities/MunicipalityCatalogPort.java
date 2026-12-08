package br.com.all.zip.domain.cities;

import java.util.List;

/**
 * Lista oficial de municípios do IBGE.
 */
public interface MunicipalityCatalogPort {
    List<Municipality> fetchAll();
}
