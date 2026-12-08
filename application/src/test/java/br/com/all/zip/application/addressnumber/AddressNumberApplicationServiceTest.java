package br.com.all.zip.application.addressnumber;

import br.com.all.zip.application.geocoding.InMemoryAddressNumberRepository;
import br.com.all.zip.application.zipcode.InMemoryZipCodeRepository;
import br.com.all.zip.domain.addressnumber.CnefeAddress;
import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.StreetNameRepair;
import br.com.all.zip.domain.zipcode.ZipCode;
import org.junit.jupiter.api.Test;

import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

class AddressNumberApplicationServiceTest {

    @Test
    void importsInBatchesAndCounts() {
        var repository = new InMemoryAddressNumberRepository();
        var service = new AddressNumberApplicationService(repository, new InMemoryZipCodeRepository(), new StreetNameRepair(), 2);

        var report = service.importAddresses(LongStream.rangeClosed(1, 5).mapToObj(id ->
                new CnefeAddress(id, ZipCode.of("06010010"), "3534401", "RUA", null, "X",
                        id == 5 ? null : (int) id * 10, null, GeoPoint.of(-23.5, -46.7), id <= 3 ? 1 : 4)));

        assertThat(report).isEqualTo(new CnefeAddressImportReport(5, 3, 4));
        assertThat(repository.batchSizes).containsExactly(2, 2, 1);
    }

    @Test
    void emptyStreamWritesNothing() {
        var repository = new InMemoryAddressNumberRepository();

        assertThat(new AddressNumberApplicationService(repository, new InMemoryZipCodeRepository(), new StreetNameRepair()).importAddresses(java.util.stream.Stream.empty()))
                .isEqualTo(new CnefeAddressImportReport(0, 0, 0));
        assertThat(repository.batchSizes).isEmpty();
    }

    private static CnefeAddress address(long id, String zip, String municipality, String street, double lat) {
        return new CnefeAddress(id, ZipCode.of(zip), municipality, null, null, street, (int) id, null,
                GeoPoint.of(lat, -46.7), 1);
    }

    @Test
    void createsZipCodesThatOnlyExistInCnefe() {
        var zipCodes = new InMemoryZipCodeRepository();
        var addresses = new InMemoryAddressNumberRepository().city("3534401", 9924).base(zipCodes::contains);
        addresses.upsert(java.util.List.of(
                address(1, "06999001", "3534401", "RUA NOVA DA VILA", -23.50),
                address(2, "06999001", "3534401", "RUA NOVA DA VILA", -23.52),
                address(3, "06999001", "3534401", "TRAVESSA NOVA", -23.54),
                address(4, "06999002", "9999999", "RUA SEM CIDADE", -23.5),
                address(5, "06999003", "3534401", " ", -23.5)));
        var service = new AddressNumberApplicationService(addresses, zipCodes, new StreetNameRepair(), 2);

        var report = service.createMissingZipCodes();

        assertThat(report).isEqualTo(new NewZipCodesReport(3, 1, 1, 1));
        assertThat(zipCodes.inserted).hasSize(1);
        var created = zipCodes.inserted.getFirst();
        assertThat(created.zipCode()).isEqualTo(ZipCode.of("06999001"));
        assertThat(created.street()).isEqualTo("Rua Nova da Vila");
        assertThat(created.cityId()).isEqualTo(9924);
        assertThat(created.source()).isEqualTo(DataSource.CNEFE);
        assertThat(created.location().latitude()).isEqualByComparingTo("-23.52");
        assertThat(service.createMissingZipCodes().created()).isZero();
    }
}
