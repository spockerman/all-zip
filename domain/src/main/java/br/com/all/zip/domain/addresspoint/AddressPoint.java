package br.com.all.zip.domain.addresspoint;

import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;

import java.time.Instant;

/**
 * Ponto de um imóvel confirmado por um sistema consumidor (ex.: o atendente marcou no mapa).
 * Tem prioridade sobre as coordenadas estimadas para o mesmo CEP, número e complemento.
 */
public record AddressPoint(Long id, Integer zipCodeId, ZipCode zipCode, String number, String complement,
                           String referenceNote, GeoPoint location, String sourceSystem,
                           Instant createdAt, Instant updatedAt) {
}
