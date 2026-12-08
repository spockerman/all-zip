package br.com.all.zip.domain.cities;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MunicipalityMatcherTest {

    private final MunicipalityMatcher matcher = new MunicipalityMatcher(List.of(
            new Municipality("3534401", "Osasco", "SP"),
            new Municipality("1100015", "Alta Floresta D'Oeste", "RO"),
            new Municipality("3550308", "São Paulo", "SP")));

    @Test
    void matchesByNameAndStateIgnoringAccentsCaseAndPunctuation() {
        assertThat(matcher.match(city("OSASCO", "SP"))).get().extracting(Municipality::ibgeCode).isEqualTo("3534401");
        assertThat(matcher.match(city("Sao Paulo", "sp"))).isPresent();
        assertThat(matcher.match(city("Alta Floresta d Oeste", "RO"))).isPresent();
    }

    @Test
    void sameNameInAnotherStateOrLocalityDoesNotMatch() {
        assertThat(matcher.match(city("Osasco", "RJ"))).isEmpty();
        assertThat(matcher.match(city("Quitaúna", "SP"))).isEmpty();
        assertThat(matcher.match(city(null, "SP"))).isEmpty();
        assertThat(matcher.match(city("Osasco", null))).isEmpty();
    }

    private static City city(String name, String uf) {
        return new City(1, name, "slug", null, 26, "São Paulo", uf);
    }
}
