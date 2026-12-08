package br.com.all.zip.application.addressnumber;

import br.com.all.zip.application.geocoding.InMemoryAddressNumberRepository;
import br.com.all.zip.domain.addressnumber.CnefeAddress;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;
import org.junit.jupiter.api.Test;

import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

class AddressNumberApplicationServiceTest {

    @Test
    void importsInBatchesAndCounts() {
        var repository = new InMemoryAddressNumberRepository();
        var service = new AddressNumberApplicationService(repository, 2);

        var report = service.importAddresses(LongStream.rangeClosed(1, 5).mapToObj(id ->
                new CnefeAddress(id, ZipCode.of("06010010"), "3534401", "RUA", null, "X",
                        id == 5 ? null : (int) id * 10, null, GeoPoint.of(-23.5, -46.7), id <= 3 ? 1 : 4)));

        assertThat(report).isEqualTo(new CnefeAddressImportReport(5, 3, 4));
        assertThat(repository.batchSizes).containsExactly(2, 2, 1);
    }

    @Test
    void emptyStreamWritesNothing() {
        var repository = new InMemoryAddressNumberRepository();

        assertThat(new AddressNumberApplicationService(repository).importAddresses(java.util.stream.Stream.empty()))
                .isEqualTo(new CnefeAddressImportReport(0, 0, 0));
        assertThat(repository.batchSizes).isEmpty();
    }
}
