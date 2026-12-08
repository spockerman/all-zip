package br.com.all.zip.domain.zipcode;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeoPointTest {

    @Test
    void parsesLegacyText() {
        var point = GeoPoint.parse(" -23.5298563", "-46.7751999 ").orElseThrow();
        assertThat(point.latitude()).isEqualByComparingTo("-23.5298563");
        assertThat(point.longitude()).isEqualByComparingTo("-46.7751999");
    }

    @Test
    void blankOrInvalidTextHasNoPoint() {
        assertThat(GeoPoint.parse("", "")).isEmpty();
        assertThat(GeoPoint.parse(null, "-46.7")).isEmpty();
        assertThat(GeoPoint.parse("-23.5", null)).isEmpty();
        assertThat(GeoPoint.parse("abc", "-46.7")).isEmpty();
        assertThat(GeoPoint.parse("-123.5", "-46.7")).isEmpty();
    }

    @Test
    void validatesRanges() {
        assertThat(GeoPoint.of(90, -180).latitude()).isEqualByComparingTo("90");
        assertThatThrownBy(() -> GeoPoint.of(90.1, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> GeoPoint.of(0, 180.1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GeoPoint(null, BigDecimal.ONE)).isInstanceOf(IllegalArgumentException.class);
    }
}
