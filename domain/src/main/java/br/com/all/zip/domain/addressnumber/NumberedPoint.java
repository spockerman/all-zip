package br.com.all.zip.domain.addressnumber;

import br.com.all.zip.domain.zipcode.GeoPoint;

/** Coordenada conhecida de um número da rua. */
public record NumberedPoint(int number, GeoPoint location) {
}
