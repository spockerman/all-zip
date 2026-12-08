package br.com.all.zip.application.zipcode.port.in;

import br.com.all.zip.domain.zipcode.ZipCodeAddress;

public interface FindZipCodeUseCase {
    /** Consulta só a base local. Não grava nada. */
    ZipCodeAddress find(String rawZipCode);
}
