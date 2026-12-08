package br.com.all.zip.domain.zipcode;

/**
 * Quanto vale a coordenada devolvida. Da mais exata para a menos exata, exceto MANUAL.
 */
public enum LocationPrecision {
    /** Ponto do imóvel no CNEFE (mesmo CEP e número). */
    ADDRESS,
    /** Estimado entre os dois números conhecidos mais próximos do mesmo lado da rua. */
    INTERPOLATED,
    /** Centro dos endereços do CEP no CNEFE. */
    STREET,
    /** Coordenada do CEP: trecho de rua ou rua inteira. */
    ZIP_CODE,
    /** Ponto confirmado por um sistema consumidor (address point). */
    MANUAL
}
