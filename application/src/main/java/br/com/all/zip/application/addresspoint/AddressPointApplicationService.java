package br.com.all.zip.application.addresspoint;

import br.com.all.zip.application.addresspoint.port.in.SaveAddressPointUseCase;
import br.com.all.zip.domain.AddressPoint.AddressPoint;
import br.com.all.zip.domain.AddressPoint.AddressPointRepository;

public class AddressPointApplicationService implements SaveAddressPointUseCase {

    private final AddressPointRepository repository;

    public AddressPointApplicationService(AddressPointRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(AddressPoint addressPoint) {
        repository.save(addressPoint);
    }
}
