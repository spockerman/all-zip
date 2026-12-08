package br.com.all.zip.domain.zipcode;

/**
 * De onde veio um dado do CEP (logradouro ou coordenada).
 */
public enum DataSource {
    /** Carga antiga do all-zip, com logradouros cortados no primeiro acento. */
    LEGACY_SEED,
    /** Cadastro Nacional de Endereços para Fins Estatísticos, Censo 2022 (IBGE). */
    CNEFE,
    /** Consulta ao ViaCEP. */
    VIACEP,
    /** Informado por uma pessoa ou por um sistema consumidor. */
    MANUAL
}
