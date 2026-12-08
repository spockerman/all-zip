package br.com.all.zip.domain.geo;

import br.com.all.zip.domain.zipcode.GeoPoint;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NearbyQueryTest {

    private final GeoPoint osasco = GeoPoint.of(-23.53, -46.78);

    @Test
    void acceptsRadiusInRange() {
        assertThat(new NearbyQuery(osasco, 1).radiusMeters()).isEqualTo(1);
        assertThat(new NearbyQuery(osasco, NearbyQuery.MAX_RADIUS_METERS).center()).isEqualTo(osasco);
    }

    @Test
    void rejectsRadiusOutOfRangeOrMissingCenter() {
        assertThatThrownBy(() -> new NearbyQuery(osasco, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NearbyQuery(osasco, 5_001)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new NearbyQuery(null, 100)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nothingNearbyNamesThePoint() {
        assertThat(new NothingNearbyException(osasco, 2000)).hasMessageContaining("2000 m").hasMessageContaining("-23.53");
        assertThat(new Located<>("x", 12.5).distanceMeters()).isEqualTo(12.5);
    }
}
