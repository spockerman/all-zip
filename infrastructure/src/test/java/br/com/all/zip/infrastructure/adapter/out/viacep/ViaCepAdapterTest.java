package br.com.all.zip.infrastructure.adapter.out.viacep;

import br.com.all.zip.domain.viaCep.ViaCepUnavailableException;
import br.com.all.zip.domain.zipcode.ZipCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ViaCepAdapterTest {

    private MockRestServiceServer server;
    private ViaCepAdapter adapter;

    @BeforeEach
    void setUp() {
        var builder = RestClient.builder().baseUrl("https://viacep.test/ws");
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new ViaCepAdapter(builder.build());
    }

    @Test
    void mapsTheAnswer() {
        server.expect(requestTo("https://viacep.test/ws/06010030/json/")).andRespond(withSuccess("""
                {"cep":"06010-030","logradouro":"Rua Antônio Agú","bairro":"Centro","localidade":"Osasco",
                 "uf":"SP","estado":"São Paulo","ibge":"3534401","ddd":"11"}
                """, MediaType.APPLICATION_JSON));

        var address = adapter.findByZipCode(ZipCode.of("06010-030")).orElseThrow();

        assertThat(address.getLogradouro()).isEqualTo("Rua Antônio Agú");
        assertThat(address.getIbge()).isEqualTo("3534401");
        assertThat(address.getDdd()).isEqualTo("11");
    }

    @Test
    void erroMeansUnknown() {
        server.expect(requestTo("https://viacep.test/ws/99999999/json/"))
                .andRespond(withSuccess("{\"erro\": \"true\"}", MediaType.APPLICATION_JSON));

        assertThat(adapter.findByZipCode(ZipCode.of("99999999"))).isEmpty();
    }

    @Test
    void booleanErroMeansUnknown() {
        server.expect(requestTo("https://viacep.test/ws/99999998/json/"))
                .andRespond(withSuccess("{\"erro\": true}", MediaType.APPLICATION_JSON));

        assertThat(adapter.findByZipCode(ZipCode.of("99999998"))).isEmpty();
    }

    @Test
    void badRequestMeansUnknown() {
        server.expect(requestTo("https://viacep.test/ws/00000000/json/"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThat(adapter.findByZipCode(ZipCode.of("00000000"))).isEmpty();
    }

    @Test
    void serverErrorIsUnavailable() {
        server.expect(requestTo("https://viacep.test/ws/06010030/json/")).andRespond(withServerError());

        assertThatThrownBy(() -> adapter.findByZipCode(ZipCode.of("06010030")))
                .isInstanceOf(ViaCepUnavailableException.class);
    }
}
