package br.com.all.zip.domain.zipcode;

/**
 * Quanto vale a coordenada devolvida. A etapa 3 acrescenta a precisão por imóvel.
 */
public enum LocationPrecision {
    /** Coordenada do CEP: trecho de rua ou rua inteira. */
    ZIP_CODE,
    /** Ponto confirmado por um sistema consumidor (address point). */
    MANUAL
}
