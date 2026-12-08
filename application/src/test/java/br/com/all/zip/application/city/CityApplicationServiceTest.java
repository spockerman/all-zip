package br.com.all.zip.application.city;

import br.com.all.zip.domain.cities.City;
import br.com.all.zip.domain.cities.CityRepository;
import br.com.all.zip.domain.cities.Municipality;
import br.com.all.zip.domain.exception.CityNotFoundException;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CityApplicationServiceTest {

    private final Map<Integer, City> cities = new LinkedHashMap<>();
    private final List<String> searches = new ArrayList<>();
    private int ibgeUpdates;

    private final CityRepository repository = new CityRepository() {
        public Optional<City> findById(Integer id) { return Optional.ofNullable(cities.get(id)); }
        public PageResult<City> search(Integer stateId, String nameQuery, PageQuery page) {
            searches.add(stateId + "|" + nameQuery);
            return new PageResult<>(List.copyOf(cities.values()), page.page(), page.size(), cities.size());
        }
        public List<City> findAll() { return List.copyOf(cities.values()); }
        public void updateIbgeCode(Integer cityId, String ibgeCode) {
            ibgeUpdates++;
            var c = cities.get(cityId);
            cities.put(cityId, new City(c.id(), c.name(), c.slug(), ibgeCode, c.stateId(), c.stateName(), c.stateInitials()));
        }
    };

    private final CityApplicationService service = new CityApplicationService(repository, () -> List.of(
            new Municipality("3534401", "Osasco", "SP"),
            new Municipality("3505708", "Barueri", "SP"),
            new Municipality("3550308", "São Paulo", "SP")));

    CityApplicationServiceTest() {
        add(9924, "Osasco", null);
        add(9870, "Barueri", "3505708");
        add(9925, "Quitaúna", null);
        add(9926, "OSASCO", null);
    }

    @Test
    void findsCity() {
        assertThat(service.find(9924).name()).isEqualTo("Osasco");
        assertThatThrownBy(() -> service.find(1)).isInstanceOf(CityNotFoundException.class);
    }

    @Test
    void searchNormalizesBlankQuery() {
        service.search(26, "  ", new PageQuery(0, 10));
        service.search(null, " osa ", new PageQuery(0, 10));
        assertThat(searches).containsExactly("26|null", "null|osa");
    }

    @Test
    void importsIbgeCodesOncePerMunicipality() {
        var report = service.importCodes();

        assertThat(report.municipalities()).isEqualTo(3);
        assertThat(report.matched()).isEqualTo(2);
        assertThat(report.municipalitiesWithoutCity()).containsExactly("São Paulo/SP (3550308)");
        assertThat(cities.get(9924).ibgeCode()).isEqualTo("3534401");
        assertThat(cities.get(9926).ibgeCode()).isNull();
        assertThat(ibgeUpdates).isEqualTo(1);
    }

    private void add(int id, String name, String ibge) {
        cities.put(id, new City(id, name, name.toLowerCase(), ibge, 26, "São Paulo", "SP"));
    }
}
