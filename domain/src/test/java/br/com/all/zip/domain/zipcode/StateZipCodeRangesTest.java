package br.com.all.zip.domain.zipcode;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StateZipCodeRangesTest {

    @Test
    void zipCodeInsideTheStateRangeIsNotSuspect() {
        assertThat(StateZipCodeRanges.isOutOfRange("SP", ZipCode.of("06010-010"))).isFalse();
        assertThat(StateZipCodeRanges.isOutOfRange("SP", ZipCode.of("01000-000"))).isFalse();
        assertThat(StateZipCodeRanges.isOutOfRange("SP", ZipCode.of("19999-999"))).isFalse();
        assertThat(StateZipCodeRanges.isOutOfRange("mg", ZipCode.of("31317-200"))).isFalse();
    }

    @Test
    void zipCodeOutsideTheStateRangeIsSuspect() {
        assertThat(StateZipCodeRanges.isOutOfRange("SP", ZipCode.of("31317-200"))).isTrue();
        assertThat(StateZipCodeRanges.isOutOfRange("SP", ZipCode.of("20000-000"))).isTrue();
        assertThat(StateZipCodeRanges.isOutOfRange("RJ", ZipCode.of("19999-999"))).isTrue();
    }

    @Test
    void statesWithTwoRangesAcceptBoth() {
        assertThat(StateZipCodeRanges.isOutOfRange("DF", ZipCode.of("70040-010"))).isFalse();
        assertThat(StateZipCodeRanges.isOutOfRange("DF", ZipCode.of("73000-000"))).isFalse();
        assertThat(StateZipCodeRanges.isOutOfRange("DF", ZipCode.of("72800-000"))).isTrue();
        assertThat(StateZipCodeRanges.isOutOfRange("GO", ZipCode.of("72800-000"))).isFalse();
        assertThat(StateZipCodeRanges.isOutOfRange("GO", ZipCode.of("74000-000"))).isFalse();
        assertThat(StateZipCodeRanges.isOutOfRange("AM", ZipCode.of("69300-000"))).isTrue();
        assertThat(StateZipCodeRanges.isOutOfRange("RR", ZipCode.of("69300-000"))).isFalse();
    }

    @Test
    void unknownStateCannotBeChecked() {
        assertThat(StateZipCodeRanges.isOutOfRange(null, ZipCode.of("31317-200"))).isFalse();
        assertThat(StateZipCodeRanges.isOutOfRange("XX", ZipCode.of("31317-200"))).isFalse();
    }
}
