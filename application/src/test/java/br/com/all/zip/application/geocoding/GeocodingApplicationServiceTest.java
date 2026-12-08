package br.com.all.zip.application.geocoding;

import br.com.all.zip.application.zipcode.InMemoryZipCodeRepository;
import br.com.all.zip.domain.addressnumber.CnefeAddress;
import br.com.all.zip.domain.addressnumber.LocationNotFoundException;
import br.com.all.zip.domain.addresspoint.AddressPoint;
import br.com.all.zip.domain.addresspoint.AddressPointRepository;
import br.com.all.zip.domain.addresspoint.NewAddressPoint;
import br.com.all.zip.domain.geo.NothingNearbyException;
import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.LocationPrecision;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import br.com.all.zip.domain.zipcode.ZipCodeNotFoundException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeocodingApplicationServiceTest {

    private static final ZipCodeAddress.CityRef OSASCO = new ZipCodeAddress.CityRef(9924, "3534401", "Osasco");
    private static final ZipCode RUA = ZipCode.of("06010-010");
    private static final ZipCode SEM_CNEFE = ZipCode.of("06010-020");
    private static final ZipCode SEM_PONTO = ZipCode.of("06010-030");

    private final InMemoryZipCodeRepository zipCodes = new InMemoryZipCodeRepository()
            .add(zip(1, RUA, GeoPoint.of(-23.5300, -46.7700)))
            .add(zip(2, SEM_CNEFE, GeoPoint.of(-23.5400, -46.7800)))
            .add(zip(3, SEM_PONTO, null));
    private final InMemoryAddressNumberRepository numbers = new InMemoryAddressNumberRepository();
    private final List<AddressPoint> points = new ArrayList<>();

    private final AddressPointRepository addressPoints = new AddressPointRepository() {
        @Override
        public AddressPoint save(Integer zipCodeId, NewAddressPoint point) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<AddressPoint> findByZipCode(ZipCode zipCode, String number) {
            return points.stream().filter(p -> p.zipCode().equals(zipCode) && p.number().equalsIgnoreCase(number))
                    .toList();
        }
    };

    private final GeocodingApplicationService service = new GeocodingApplicationService(zipCodes, numbers,
            addressPoints);

    GeocodingApplicationServiceTest() {
        numbers.upsert(List.of(
                cnefe(1, RUA, 100, -23.5000, -46.7000, 1),
                cnefe(2, RUA, 100, -23.5002, -46.7002, 2),
                cnefe(3, RUA, 200, -23.5100, -46.7200, 1),
                cnefe(4, RUA, 151, -23.6000, -46.8000, 1),
                cnefe(5, RUA, 300, -23.5200, -46.7300, 5)));
    }

    @Test
    void exactNumberUsesTheBuildingPoint() {
        var result = service.geocode("06010010", "100");

        assertThat(result.precision()).isEqualTo(LocationPrecision.ADDRESS);
        assertThat(result.location().latitude()).isEqualByComparingTo("-23.5001");
        assertThat(result.number()).isEqualTo("100");
        assertThat(result.address().id()).isEqualTo(1);
    }

    @Test
    void missingNumberIsInterpolatedOnTheSameSide() {
        var result = service.geocode("06010-010", "150");

        assertThat(result.precision()).isEqualTo(LocationPrecision.INTERPOLATED);
        assertThat(result.location().latitude()).isEqualByComparingTo("-23.5050");
    }

    @Test
    void numberOutsideKnownRangeFallsBackToStreetCenter() {
        var result = service.geocode("06010-010", "500");

        assertThat(result.precision()).isEqualTo(LocationPrecision.STREET);
    }

    @Test
    void nonNumericOrMissingNumberUsesStreetCenter() {
        assertThat(service.geocode("06010-010", "SN").precision()).isEqualTo(LocationPrecision.STREET);
        assertThat(service.geocode("06010-010", " ").precision()).isEqualTo(LocationPrecision.STREET);
        assertThat(service.geocode("06010-010", null).number()).isNull();
    }

    @Test
    void zipCodeWithoutCnefeUsesItsOwnPoint() {
        var result = service.geocode("06010-020", "10");

        assertThat(result.precision()).isEqualTo(LocationPrecision.ZIP_CODE);
        assertThat(result.location()).isEqualTo(GeoPoint.of(-23.5400, -46.7800));
    }

    @Test
    void confirmedPointWinsAndPrefersTheOneWithoutComplement() {
        points.add(point(7L, RUA, "100", "fundos", GeoPoint.of(-23.1, -46.1)));
        points.add(point(8L, RUA, "100", null, GeoPoint.of(-23.2, -46.2)));
        points.add(point(9L, RUA, "100", null, null));

        var result = service.geocode("06010-010", "100");

        assertThat(result.precision()).isEqualTo(LocationPrecision.MANUAL);
        assertThat(result.location()).isEqualTo(GeoPoint.of(-23.2, -46.2));
    }

    @Test
    void unknownZipCodeOrNoCoordinate() {
        assertThatThrownBy(() -> service.geocode("99999-999", "1")).isInstanceOf(ZipCodeNotFoundException.class);
        assertThatThrownBy(() -> service.geocode("06010-030", "1")).isInstanceOf(LocationNotFoundException.class);
    }

    @Test
    void reversePrefersTheBuildingWhenClose() {
        var result = service.reverse(GeoPoint.of(-23.51001, -46.72001));

        assertThat(result.precision()).isEqualTo(LocationPrecision.ADDRESS);
        assertThat(result.number()).isEqualTo("200");
        assertThat(result.address().zipCode()).isEqualTo(RUA);
        assertThat(result.distanceMeters()).isLessThan(5);
    }

    @Test
    void reverseUsesTheZipCodeWhenNoBuildingIsClose() {
        var result = service.reverse(GeoPoint.of(-23.5401, -46.7801));

        assertThat(result.precision()).isEqualTo(LocationPrecision.ZIP_CODE);
        assertThat(result.address().zipCode()).isEqualTo(SEM_CNEFE);
        assertThat(result.number()).isNull();
    }

    @Test
    void reverseFallsBackToAFarBuildingWhenThereIsNoZipCodePoint() {
        var onlyNumbers = new GeocodingApplicationService(new InMemoryZipCodeRepository().add(zip(1, RUA, null)),
                numbers, addressPoints);

        var result = onlyNumbers.reverse(GeoPoint.of(-23.5030, -46.7030));

        assertThat(result.precision()).isEqualTo(LocationPrecision.ADDRESS);
        assertThat(result.distanceMeters()).isGreaterThan(150);
    }

    @Test
    void reverseFarFromEverything() {
        assertThatThrownBy(() -> service.reverse(GeoPoint.of(-3.1, -60.0))).isInstanceOf(NothingNearbyException.class);
    }

    private static ZipCodeAddress zip(int id, ZipCode code, GeoPoint location) {
        return new ZipCodeAddress(id, code, "Rua X", null, DataSource.CNEFE, null, OSASCO, null, location,
                location == null ? null : DataSource.LEGACY_SEED, 11);
    }

    private static CnefeAddress cnefe(long id, ZipCode zip, int number, double lat, double lon, int level) {
        return new CnefeAddress(id, zip, "3534401", "RUA", null, "X", number, null, GeoPoint.of(lat, lon), level);
    }

    private static AddressPoint point(long id, ZipCode zip, String number, String complement, GeoPoint location) {
        var now = Instant.parse("2026-12-08T12:00:00Z");
        return new AddressPoint(id, 1, zip, number, complement, null, location, "ecitizen", now, now);
    }
}
