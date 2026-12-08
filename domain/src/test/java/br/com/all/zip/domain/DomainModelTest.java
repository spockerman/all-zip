package br.com.all.zip.domain;

import br.com.all.zip.domain.AddressPoint.AddressPoint;
import br.com.all.zip.domain.address.Address;
import br.com.all.zip.domain.cities.City;
import br.com.all.zip.domain.exception.AddressNotFoundException;
import br.com.all.zip.domain.exception.CityNotFoundException;
import br.com.all.zip.domain.exception.StateNotFoundException;
import br.com.all.zip.domain.exception.ZipCodeNotFoundException;
import br.com.all.zip.domain.states.State;
import br.com.all.zip.domain.viaCep.ViaCepAddress;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class DomainModelTest {

    @Test
    void stateKeepsValuesAndNewStateHasNoId() {
        var state = State.with(26, "São Paulo", "SP");
        assertThat(state.getId()).isEqualTo(26);
        assertThat(state.getName()).isEqualTo("São Paulo");
        assertThat(state.getInitials()).isEqualTo("SP");
        assertThat(State.newStates(26, "São Paulo", "SP").getId()).isNull();
    }

    @Test
    void cityKeepsValuesAndNewCityHasNoId() {
        var city = City.with(9924, "Osasco", 26, "São Paulo", "osasco");
        assertThat(city.getId()).isEqualTo(9924);
        assertThat(city.getName()).isEqualTo("Osasco");
        assertThat(city.getStateId()).isEqualTo(26);
        assertThat(city.getStateName()).isEqualTo("São Paulo");
        assertThat(city.getSlug()).isEqualTo("osasco");
        assertThat(City.newCities(9924, "Osasco", 26, "São Paulo", "osasco").getId()).isNull();
    }

    @Test
    void addressKeepsValuesAndNewAddressHasNoId() {
        var address = Address.with(44276, 9924, "Osasco", 39452, "Centro", "Rua Felipe Ant",
                "06010-010", "-23.5298563", "-46.7751999", "11");
        assertThat(address.getId()).isEqualTo(44276);
        assertThat(address.getCityId()).isEqualTo(9924);
        assertThat(address.getCityName()).isEqualTo("Osasco");
        assertThat(address.getDistrictId()).isEqualTo(39452);
        assertThat(address.getDistrictName()).isEqualTo("Centro");
        assertThat(address.getAddress()).isEqualTo("Rua Felipe Ant");
        assertThat(address.getPostalCode()).isEqualTo("06010-010");
        assertThat(address.getLatitude()).isEqualTo("-23.5298563");
        assertThat(address.getLongitude()).isEqualTo("-46.7751999");
        assertThat(address.getDdd()).isEqualTo("11");
        assertThat(Address.newAddress(1, 9924, "Osasco", 39452, "Centro", "Rua", "06010-010",
                null, null, "11").getId()).isNull();
    }

    @Test
    void addressPointKeepsValues() {
        var now = new Date();
        var point = AddressPoint.with(1, 44276, "120", "casa 2", "portão azul", "06010-010",
                "-23.529856", "-46.775200", now, now);
        assertThat(point.getId()).isEqualTo(1);
        assertThat(point.getAddressId()).isEqualTo(44276);
        assertThat(point.getNumber()).isEqualTo("120");
        assertThat(point.getComplement()).isEqualTo("casa 2");
        assertThat(point.getReferenceNote()).isEqualTo("portão azul");
        assertThat(point.getPostalCode()).isEqualTo("06010-010");
        assertThat(point.getLatitude()).isEqualTo("-23.529856");
        assertThat(point.getLongitude()).isEqualTo("-46.775200");
        assertThat(point.getCreatedAt()).isEqualTo(now);
        assertThat(point.getUpdatedAt()).isEqualTo(now);
        assertThat(AddressPoint.newAddressPoint(null, 44276, "120", null, null, "06010-010",
                null, null, now, now).getId()).isNull();
    }

    @Test
    void viaCepAddressKeepsValues() {
        var viaCep = new ViaCepAddress("06010-010", "Rua Felipe Antônio", "", "Centro", "Osasco",
                "SP", "São Paulo", "Sudeste", "3534401", "4923", "11", "6789");
        assertThat(viaCep.getCep()).isEqualTo("06010-010");
        assertThat(viaCep.getLogradouro()).isEqualTo("Rua Felipe Antônio");
        assertThat(viaCep.getUnidade()).isEmpty();
        assertThat(viaCep.getBairro()).isEqualTo("Centro");
        assertThat(viaCep.getLocalidade()).isEqualTo("Osasco");
        assertThat(viaCep.getUf()).isEqualTo("SP");
        assertThat(viaCep.getEstado()).isEqualTo("São Paulo");
        assertThat(viaCep.getRegiao()).isEqualTo("Sudeste");
        assertThat(viaCep.getIbge()).isEqualTo("3534401");
        assertThat(viaCep.getGia()).isEqualTo("4923");
        assertThat(viaCep.getDdd()).isEqualTo("11");
        assertThat(viaCep.getSiafi()).isEqualTo("6789");
    }

    @Test
    void exceptionsNameTheMissingItem() {
        assertThat(new AddressNotFoundException("06010-010")).hasMessageContaining("06010-010");
        assertThat(new CityNotFoundException(9924)).hasMessageContaining("9924");
        assertThat(new StateNotFoundException(26)).hasMessageContaining("26");
        assertThat(new ZipCodeNotFoundException(1)).hasMessageContaining("1");
    }
}
