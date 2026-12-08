package br.com.all.zip.domain.addressnumber;

import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AddressNumberModelTest {

    private final ZipCode cep = ZipCode.of("06010-010");
    private final GeoPoint point = GeoPoint.of(-23.53, -46.78);

    @Test
    void cnefeAddressJoinsStreetPartsAndKnowsItsPrecision() {
        var address = new CnefeAddress(1L, cep, "3534401", "AVENIDA", "PRESIDENTE", " VARGAS ", 120, null, point, 1);

        assertThat(address.streetFull()).isEqualTo("AVENIDA PRESIDENTE VARGAS");
        assertThat(address.atBuilding()).isTrue();
        assertThat(new CnefeAddress(2L, cep, null, null, "", "SÉ", null, "SN", point, 4).atBuilding()).isFalse();
    }

    @Test
    void zeroOrNegativeNumberMeansNoNumber() {
        assertThat(new CnefeAddress(1L, cep, null, "RUA", null, "X", 0, "SN", point, 1).number()).isNull();
    }

    @Test
    void geoLevelMustBeKnown() {
        assertThatThrownBy(() -> new CnefeAddress(1L, cep, null, "RUA", null, "X", 1, null, point, 7))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CnefeAddress(1L, cep, null, "RUA", null, "X", 1, null, point, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void interpolatesProportionallyToTheNumber() {
        var lower = new NumberedPoint(100, GeoPoint.of(-23.5000, -46.7000));
        var upper = new NumberedPoint(200, GeoPoint.of(-23.5100, -46.7200));

        var middle = NumberInterpolation.between(lower, upper, 150);
        var quarter = NumberInterpolation.between(lower, upper, 124);

        assertThat(middle).isEqualTo(new GeoPoint(new BigDecimal("-23.5050000"), new BigDecimal("-46.7100000")));
        assertThat(quarter.latitude()).isEqualByComparingTo("-23.5024");
    }

    @Test
    void interpolationNeedsTheNumberBetweenTheNeighbors() {
        var lower = new NumberedPoint(100, point);
        var upper = new NumberedPoint(200, point);
        assertThatThrownBy(() -> NumberInterpolation.between(lower, upper, 100))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> NumberInterpolation.between(lower, upper, 250))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void parsesTheLeadingNumber() {
        assertThat(NumberInterpolation.parseNumber(" 120A ")).isEqualTo(120);
        assertThat(NumberInterpolation.parseNumber("1.234")).isEqualTo(1);
        assertThat(NumberInterpolation.parseNumber("SN")).isNull();
        assertThat(NumberInterpolation.parseNumber("0")).isNull();
        assertThat(NumberInterpolation.parseNumber("")).isNull();
        assertThat(NumberInterpolation.parseNumber(null)).isNull();
        assertThat(NumberInterpolation.parseNumber("12345678901")).isNull();
    }

    @Test
    void locationNotFoundNamesTheZipCode() {
        assertThat(new LocationNotFoundException(cep)).hasMessageContaining("06010-010");
    }
}
