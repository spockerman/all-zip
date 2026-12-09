package br.com.all.zip.domain.zipcode;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ZipCodeAddressTest {

    private static final ZipCodeAddress.CityRef OSASCO = new ZipCodeAddress.CityRef(9924, "3534401", "Osasco");

    @Test
    void withStreetReturnsNewInstance() {
        var original = new ZipCodeAddress(1, ZipCode.of("06010-010"), "Rua Felipe Ant", null,
                DataSource.LEGACY_SEED, null, OSASCO, null, GeoPoint.of(-23.5, -46.7), DataSource.LEGACY_SEED, 11);

        var fixed = original.withStreet("Rua Felipe Antônio", "lado par", DataSource.CNEFE);

        assertThat(fixed.street()).isEqualTo("Rua Felipe Antônio");
        assertThat(fixed.streetDetail()).isEqualTo("lado par");
        assertThat(fixed.streetSource()).isEqualTo(DataSource.CNEFE);
        assertThat(fixed.location()).isEqualTo(original.location());
        assertThat(original.street()).isEqualTo("Rua Felipe Ant");
    }

    @Test
    void zipCodeOutsideTheStateRangeIsSuspect() {
        var sp = new ZipCodeAddress.StateRef(26, "35", "SP", "São Paulo");
        var cabreuva = new ZipCodeAddress.CityRef(1, "3508603", "Cabreúva");

        var typo = new ZipCodeAddress(1, ZipCode.of("31317-200"), "Estrada", null, DataSource.CNEFE, null,
                cabreuva, sp, null, null, null);
        var ok = new ZipCodeAddress(2, ZipCode.of("13315-000"), "Estrada", null, DataSource.CNEFE, null,
                cabreuva, sp, null, null, null);
        var withoutState = new ZipCodeAddress(3, ZipCode.of("31317-200"), "Estrada", null, DataSource.CNEFE,
                null, cabreuva, null, null, null, null);

        assertThat(typo.suspect()).isTrue();
        assertThat(ok.suspect()).isFalse();
        assertThat(withoutState.suspect()).isFalse();
    }

    @Test
    void validatesRequiredFields() {
        var zip = ZipCode.of("06010010");
        assertThatThrownBy(() -> new ZipCodeAddress(1, null, "Rua", null, DataSource.CNEFE, null, OSASCO,
                null, null, null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ZipCodeAddress(1, zip, "Rua", null, null, null, OSASCO,
                null, null, null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ZipCodeAddress(1, zip, "Rua", null, DataSource.CNEFE, null, null,
                null, null, null, null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ZipCodeAddress(1, zip, "Rua", null, DataSource.CNEFE, null, OSASCO,
                null, GeoPoint.of(0, 0), null, null)).isInstanceOf(IllegalArgumentException.class);
    }
}
