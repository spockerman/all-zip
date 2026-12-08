package br.com.all.zip.domain;

import br.com.all.zip.domain.exception.CityNotFoundException;
import br.com.all.zip.domain.exception.StateNotFoundException;
import br.com.all.zip.domain.viaCep.ViaCepAddress;
import br.com.all.zip.domain.viaCep.ViaCepUnavailableException;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeNotFoundException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DomainModelTest {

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
