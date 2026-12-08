package br.com.all.zip.application;

import br.com.all.zip.application.address.service.FindByAddressService;
import br.com.all.zip.application.address.service.FindByZipCodeService;
import br.com.all.zip.application.address.service.FindCepViaCepService;
import br.com.all.zip.application.address.service.ReconcileStreetByZipCodeService;
import br.com.all.zip.application.address.service.SaveAddressPointService;
import br.com.all.zip.application.city.service.FindAllCityService;
import br.com.all.zip.application.city.service.FindByIdCityService;
import br.com.all.zip.application.state.service.FindAllStateService;
import br.com.all.zip.application.state.service.FindByIdStateService;
import br.com.all.zip.domain.AddressPoint.AddressPoint;
import br.com.all.zip.domain.AddressPoint.AddressPointRepository;
import br.com.all.zip.domain.address.Address;
import br.com.all.zip.domain.address.AddressRepository;
import br.com.all.zip.domain.address.StreetReconciliationPolicy;
import br.com.all.zip.domain.cities.City;
import br.com.all.zip.domain.cities.CityRepository;
import br.com.all.zip.domain.exception.AddressNotFoundException;
import br.com.all.zip.domain.exception.CityNotFoundException;
import br.com.all.zip.domain.exception.StateNotFoundException;
import br.com.all.zip.domain.states.State;
import br.com.all.zip.domain.states.StateRepository;
import br.com.all.zip.domain.viaCep.ViaCepAddress;
import br.com.all.zip.domain.viaCep.ViaCepLookupPort;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationServicesTest {

    private static final Address OSASCO_CENTRO = Address.with(44276, 9924, "Osasco", 39452, "Centro",
            "Rua Felipe Ant", "06010-010", "-23.5298563", "-46.7751999", "11");

    private final FakeAddressRepository addresses = new FakeAddressRepository();

    @Test
    void findsAddressByZipCode() {
        addresses.save(OSASCO_CENTRO);
        assertThat(new FindByZipCodeService(addresses).execute("06010-010"))
                .extracting(Address::getId).containsExactly(44276);
    }

    @Test
    void unknownZipCodeThrowsNotFound() {
        assertThatThrownBy(() -> new FindByZipCodeService(addresses).execute("00000-000"))
                .isInstanceOf(AddressNotFoundException.class);
    }

    @Test
    void findsAddressByStreetName() {
        addresses.save(OSASCO_CENTRO);
        assertThat(new FindByAddressService(addresses).execute("Rua Felipe Ant")).hasSize(1);
        assertThat(new FindByAddressService(addresses).execute("Rua Inexistente")).isEmpty();
    }

    @Test
    void reconciliationReturnsEmptyForUnknownZipCode() {
        var service = new ReconcileStreetByZipCodeService(addresses, cep -> viaCep("Rua X"),
                new StreetReconciliationPolicy());
        assertThat(service.execute("00000-000")).isEmpty();
    }

    @Test
    void reconciliationUpdatesStreetWhenViaCepDiffers() {
        addresses.save(OSASCO_CENTRO);
        var service = new ReconcileStreetByZipCodeService(addresses, cep -> viaCep("Rua Felipe Antônio"),
                new StreetReconciliationPolicy());

        var result = service.execute("06010-010");

        assertThat(result).extracting(Address::getAddress).containsExactly("Rua Felipe Antônio");
        assertThat(addresses.findByZipCode("06010-010")).get()
                .extracting(Address::getAddress).isEqualTo("Rua Felipe Antônio");
    }

    @Test
    void reconciliationKeepsStreetWhenViaCepMatches() {
        addresses.save(OSASCO_CENTRO);
        var service = new ReconcileStreetByZipCodeService(addresses, cep -> viaCep("rua felipe ant"),
                new StreetReconciliationPolicy());

        assertThat(service.execute("06010-010")).extracting(Address::getAddress)
                .containsExactly("Rua Felipe Ant");
    }

    @Test
    void viaCepServiceDelegatesToPort() {
        ViaCepLookupPort port = cep -> viaCep("Rua Felipe Antônio");
        assertThat(new FindCepViaCepService(port).execute("06010-010").getLogradouro())
                .isEqualTo("Rua Felipe Antônio");
    }

    @Test
    void savesAddressPoint() {
        var saved = new ArrayList<AddressPoint>();
        AddressPointRepository repository = saved::add;
        var now = new Date();
        new SaveAddressPointService(repository).execute(
                AddressPoint.with(null, 44276, "120", null, null, "06010-010", "-23.5", "-46.7", now, now));
        assertThat(saved).hasSize(1);
    }

    @Test
    void cityServices() {
        var city = City.with(9924, "Osasco", 26, "São Paulo", "osasco");
        CityRepository repository = new CityRepository() {
            public Optional<City> findById(Integer id) { return id == 9924 ? Optional.of(city) : Optional.empty(); }
            public List<City> findAll() { return List.of(city); }
        };
        assertThat(new FindAllCityService(repository).execute()).containsExactly(city);
        assertThat(new FindByIdCityService(repository).execute(9924)).isEqualTo(city);
        assertThatThrownBy(() -> new FindByIdCityService(repository).execute(1))
                .isInstanceOf(CityNotFoundException.class);
    }

    @Test
    void stateServices() {
        var state = State.with(26, "São Paulo", "SP");
        StateRepository repository = new StateRepository() {
            public List<State> findAll() { return List.of(state); }
            public Optional<State> findById(Integer id) { return id == 26 ? Optional.of(state) : Optional.empty(); }
        };
        assertThat(new FindAllStateService(repository).execute()).containsExactly(state);
        assertThat(new FindByIdStateService(repository).execute(26)).isEqualTo(state);
        assertThatThrownBy(() -> new FindByIdStateService(repository).execute(1))
                .isInstanceOf(StateNotFoundException.class);
    }

    private static ViaCepAddress viaCep(String street) {
        return new ViaCepAddress("06010-010", street, "", "Centro", "Osasco", "SP", "São Paulo",
                "Sudeste", "3534401", "", "11", "");
    }

    private static final class FakeAddressRepository implements AddressRepository {
        private final Map<Integer, Address> byId = new LinkedHashMap<>();

        @Override
        public Optional<Address> findById(Integer id) {
            return Optional.ofNullable(byId.get(id));
        }

        @Override
        public Optional<Address> findByZipCode(String zipCode) {
            return byId.values().stream().filter(a -> a.getPostalCode().equals(zipCode)).findFirst();
        }

        @Override
        public List<Address> findByAddress(String address) {
            return byId.values().stream().filter(a -> a.getAddress().equals(address)).toList();
        }

        @Override
        public void save(Address address) {
            byId.put(address.getId(), address);
        }
    }
}
