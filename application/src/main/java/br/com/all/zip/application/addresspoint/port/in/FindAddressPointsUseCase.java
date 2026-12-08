package br.com.all.zip.application.addresspoint.port.in;

import br.com.all.zip.domain.addresspoint.AddressPoint;

import java.util.List;

public interface FindAddressPointsUseCase {
    List<AddressPoint> find(String rawZipCode, String number);
}
