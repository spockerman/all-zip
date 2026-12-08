package br.com.all.zip.application.zipcode;

import br.com.all.zip.domain.geo.NearbyQuery;
import br.com.all.zip.domain.geo.NothingNearbyException;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.StreetNameRepair;
import br.com.all.zip.domain.zipcode.StreetReconciliationPolicy;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StreetAndGeoSearchTest {

    private static final ZipCodeAddress.CityRef OSASCO = new ZipCodeAddress.CityRef(9924, "3534401", "Osasco");
    private static final ZipCodeAddress.CityRef BARUERI = new ZipCodeAddress.CityRef(9870, "3505708", "Barueri");

    private final InMemoryZipCodeRepository repository = new InMemoryZipCodeRepository()
            .add(address(1, "06010010", "Rua Felipe Antônio de Souza", OSASCO, GeoPoint.of(-23.5300, -46.7760)))
            .add(address(2, "06010020", "Rua Antônio Agú", OSASCO, GeoPoint.of(-23.5320, -46.7790)))
            .add(address(3, "06401000", "Rua Antônio Agú", BARUERI, GeoPoint.of(-23.5110, -46.8760)))
            .add(address(4, "06010030", "Praça Felipe", OSASCO, null));

    private final ZipCodeApplicationService service = new ZipCodeApplicationService(repository,
            zipCode -> Optional.empty(), new StreetReconciliationPolicy(), new StreetNameRepair(), () -> { });

    @Test
    void searchesStreetsByWordsIgnoringAccents() {
        var result = service.searchStreets("antonio agu", null, new PageQuery(0, 10));

        assertThat(result.items()).extracting(a -> a.zipCode().digits()).containsExactly("06010020", "06401000");
        assertThat(result.totalItems()).isEqualTo(2);
    }

    @Test
    void searchesStreetsInOneCity() {
        var result = service.searchStreets("Antônio", 9924, new PageQuery(0, 10));

        assertThat(result.items()).extracting(ZipCodeAddress::id).containsExactlyInAnyOrder(1, 2);
    }

    @Test
    void rejectsShortSearch() {
        assertThatThrownBy(() -> service.searchStreets("ru", null, new PageQuery(0, 10)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reverseReturnsNearestZipCodeWithDistance() {
        var nearest = service.reverse(GeoPoint.of(-23.5301, -46.7761));

        assertThat(nearest.item().id()).isEqualTo(1);
        assertThat(nearest.distanceMeters()).isLessThan(20);
    }

    @Test
    void reverseFailsWhenNothingIsClose() {
        assertThatThrownBy(() -> service.reverse(GeoPoint.of(-3.1, -60.0)))
                .isInstanceOf(NothingNearbyException.class);
    }

    @Test
    void nearbyListsByDistanceWithinRadius() {
        var result = service.findNearby(new NearbyQuery(GeoPoint.of(-23.5300, -46.7760), 1_000), new PageQuery(0, 10));

        assertThat(result.items()).extracting(l -> l.item().id()).containsExactly(1, 2);
    }

    private static ZipCodeAddress address(int id, String code, String street, ZipCodeAddress.CityRef city,
                                          GeoPoint location) {
        return new ZipCodeAddress(id, new ZipCode(code), street, null, DataSource.CNEFE, null, city, null,
                location, location == null ? null : DataSource.LEGACY_SEED, 11);
    }
}
