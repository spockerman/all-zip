package br.com.all.zip.application.addressnumber.port.in;

import br.com.all.zip.application.addressnumber.CnefeAddressImportReport;
import br.com.all.zip.domain.addressnumber.CnefeAddress;

import java.util.stream.Stream;

public interface ImportCnefeAddressesUseCase {
    CnefeAddressImportReport importAddresses(Stream<CnefeAddress> addresses);
}
