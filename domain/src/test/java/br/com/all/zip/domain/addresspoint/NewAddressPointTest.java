package br.com.all.zip.domain.addresspoint;

import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NewAddressPointTest {

    private final ZipCode cep = ZipCode.of("06010-010");
    private final GeoPoint point = GeoPoint.of(-23.53, -46.78);

    @Test
    void stripsTextsAndTurnsBlankIntoNull() {
        var p = new NewAddressPoint(cep, " 120 ", "  ", " portão azul ", point, " ecitizen ");

        assertThat(p.number()).isEqualTo("120");
        assertThat(p.complement()).isNull();
        assertThat(p.referenceNote()).isEqualTo("portão azul");
        assertThat(p.sourceSystem()).isEqualTo("ecitizen");
    }

    @Test
    void requiresZipCodeNumberAndLocation() {
        assertThatThrownBy(() -> new NewAddressPoint(null, "1", null, null, point, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NewAddressPoint(cep, " ", null, null, point, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Number");
        assertThatThrownBy(() -> new NewAddressPoint(cep, "1", null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Location");
    }

    @Test
    void limitsLengths() {
        assertThatThrownBy(() -> new NewAddressPoint(cep, "1".repeat(21), null, null, point, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("number");
        assertThatThrownBy(() -> new NewAddressPoint(cep, "1", "x".repeat(81), null, point, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("complement");
    }
}
