package br.com.all.zip.domain.geo;

/**
 * Resultado de uma busca espacial com a distância, em metros, até o ponto pedido.
 */
public record Located<T>(T item, double distanceMeters) {
}
