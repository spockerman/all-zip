package br.com.all.zip.application.addresspoint;

import br.com.all.zip.application.addresspoint.port.in.FindAddressPointsUseCase;
import br.com.all.zip.application.addresspoint.port.in.SaveAddressPointUseCase;
import br.com.all.zip.domain.addresspoint.AddressPoint;
import br.com.all.zip.domain.addresspoint.AddressPointRepository;
import br.com.all.zip.domain.addresspoint.NewAddressPoint;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeNotFoundException;
import br.com.all.zip.domain.zipcode.ZipCodeRepository;

import java.util.List;

public class AddressPointApplicationService implements SaveAddressPointUseCase, FindAddressPointsUseCase {

    private final AddressPointRepository repository;
    private final ZipCodeRepository zipCodes;

    public AddressPointApplicationService(AddressPointRepository repository, ZipCodeRepository zipCodes) {
        this.repository = repository;
        this.zipCodes = zipCodes;
    }

    @Override
    public AddressPoint save(NewAddressPoint point) {
        var zipCode = zipCodes.findByZipCode(point.zipCode())
                .orElseThrow(() -> new ZipCodeNotFoundException(point.zipCode()));
        return repository.save(zipCode.id(), point);
    }

    @Override
    public List<AddressPoint> find(String rawZipCode, String number) {
        var zipCode = ZipCode.of(rawZipCode);
        return repository.findByZipCode(zipCode, number == null || number.isBlank() ? null : number.strip());
    }
}
