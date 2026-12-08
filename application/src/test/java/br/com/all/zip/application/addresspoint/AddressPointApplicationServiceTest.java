package br.com.all.zip.application.addresspoint;

import br.com.all.zip.application.zipcode.InMemoryZipCodeRepository;
import br.com.all.zip.domain.addresspoint.AddressPoint;
import br.com.all.zip.domain.addresspoint.AddressPointRepository;
import br.com.all.zip.domain.addresspoint.NewAddressPoint;
import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.InvalidZipCodeException;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import br.com.all.zip.domain.zipcode.ZipCodeNotFoundException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AddressPointApplicationServiceTest {

    private final List<AddressPoint> stored = new ArrayList<>();
    private final List<String> queries = new ArrayList<>();

    private final AddressPointRepository repository = new AddressPointRepository() {
        @Override
        public AddressPoint save(Integer zipCodeId, NewAddressPoint p) {
            var now = Instant.parse("2026-12-08T12:00:00Z");
            var saved = new AddressPoint((long) stored.size() + 1, zipCodeId, p.zipCode(), p.number(), p.complement(),
                    p.referenceNote(), p.location(), p.sourceSystem(), now, now);
            stored.add(saved);
            return saved;
        }

        @Override
        public List<AddressPoint> findByZipCode(ZipCode zipCode, String number) {
            queries.add(zipCode.digits() + "/" + number);
            return stored;
        }
    };

    private final AddressPointApplicationService service = new AddressPointApplicationService(repository,
            new InMemoryZipCodeRepository().add(new ZipCodeAddress(44276, new ZipCode("06010010"), "Rua X", null,
                    DataSource.CNEFE, null, new ZipCodeAddress.CityRef(9924, "3534401", "Osasco"), null, null, null,
                    11)));

    private final GeoPoint point = GeoPoint.of(-23.53, -46.78);

    @Test
    void savesLinkedToTheZipCodeOfTheBase() {
        var saved = service.save(new NewAddressPoint(ZipCode.of("06010-010"), "120", null, null, point, "ecitizen"));

        assertThat(saved.id()).isEqualTo(1L);
        assertThat(saved.zipCodeId()).isEqualTo(44276);
    }

    @Test
    void unknownZipCodeIsNotSaved() {
        assertThatThrownBy(() -> service.save(new NewAddressPoint(ZipCode.of("99999-999"), "1", null, null, point,
                null))).isInstanceOf(ZipCodeNotFoundException.class);
        assertThat(stored).isEmpty();
    }

    @Test
    void findsByZipCodeAndOptionalNumber() {
        service.find("06010-010", " 120 ");
        service.find("06010010", " ");
        service.find("06010010", null);

        assertThat(queries).containsExactly("06010010/120", "06010010/null", "06010010/null");
        assertThatThrownBy(() -> service.find("x", null)).isInstanceOf(InvalidZipCodeException.class);
    }
}
