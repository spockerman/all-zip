package br.com.all.zip.domain.addresspoint;

import br.com.all.zip.domain.zipcode.ZipCode;

import java.util.List;

public interface AddressPointRepository {

    /** Grava o ponto ligado ao CEP da base e devolve o registro com id. */
    AddressPoint save(Integer zipCodeId, NewAddressPoint point);

    /** Pontos do CEP; com número, só os desse número (sem diferenciar maiúsculas e espaços). */
    List<AddressPoint> findByZipCode(ZipCode zipCode, String number);
}
