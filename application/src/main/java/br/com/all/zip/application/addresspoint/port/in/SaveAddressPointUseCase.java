package br.com.all.zip.application.addresspoint.port.in;

import br.com.all.zip.domain.AddressPoint.AddressPoint;

public interface SaveAddressPointUseCase {
    void save(AddressPoint addressPoint);
}
