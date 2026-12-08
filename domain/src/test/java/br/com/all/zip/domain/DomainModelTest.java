package br.com.all.zip.domain;

import br.com.all.zip.domain.AddressPoint.AddressPoint;
import br.com.all.zip.domain.exception.CityNotFoundException;
import br.com.all.zip.domain.exception.StateNotFoundException;
import br.com.all.zip.domain.viaCep.ViaCepAddress;
import br.com.all.zip.domain.viaCep.ViaCepUnavailableException;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class DomainModelTest {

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
        assertThat(new CityNotFoundException(9924)).hasMessage("City with id 9924 not found.");
        assertThat(new StateNotFoundException(26)).hasMessage("State with id 26 not found.");
        assertThat(new ZipCodeNotFoundException(ZipCode.of("06010010"))).hasMessageContaining("06010-010");
        var cause = new RuntimeException("timeout");
        assertThat(new ViaCepUnavailableException("ViaCEP down", cause)).hasCause(cause);
    }
}
