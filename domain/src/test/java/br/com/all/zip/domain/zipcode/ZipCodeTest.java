package br.com.all.zip.domain.zipcode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ZipCodeTest {

    @ParameterizedTest
    @ValueSource(strings = {"06010010", "06010-010", " 06.010-010 "})
    void acceptsWithOrWithoutHyphen(String raw) {
        var zipCode = ZipCode.of(raw);
        assertThat(zipCode.digits()).isEqualTo("06010010");
        assertThat(zipCode.formatted()).isEqualTo("06010-010");
        assertThat(zipCode).hasToString("06010-010");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "0601001", "060100100", "06010-01a", "abc"})
    void rejectsInvalid(String raw) {
        assertThatThrownBy(() -> ZipCode.of(raw)).isInstanceOf(InvalidZipCodeException.class);
    }

    @Test
    void constructorRequiresEightDigits() {
        assertThatThrownBy(() -> new ZipCode("06010-010")).isInstanceOf(InvalidZipCodeException.class);
        assertThat(new ZipCode("06010010")).isEqualTo(ZipCode.of("06010-010"));
    }
}
