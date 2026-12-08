package br.com.all.zip.application.addresspoint.port.in;

import br.com.all.zip.domain.addresspoint.AddressPoint;
import br.com.all.zip.domain.addresspoint.NewAddressPoint;

public interface SaveAddressPointUseCase {
    AddressPoint save(NewAddressPoint point);
}
