package br.com.all.zip.infrastructure.adpter.outbound.http.viacep;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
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
    void mapsViaCepResponseAndSanitizesZipCode() {
        server.expect(requestTo("https://viacep.test/ws/06010010/json/"))
                .andRespond(withSuccess("""
                        {"cep":"06010-010","logradouro":"Rua Felipe Antônio","unidade":"","bairro":"Centro",
                         "localidade":"Osasco","uf":"SP","estado":"São Paulo","regiao":"Sudeste",
                         "ibge":"3534401","gia":"","ddd":"11","siafi":""}
                        """, MediaType.APPLICATION_JSON));

        var address = adapter.findCep("06010-010");

        assertThat(address.getLogradouro()).isEqualTo("Rua Felipe Antônio");
        assertThat(address.getIbge()).isEqualTo("3534401");
        server.verify();
    }

    @Test
    void notFoundWhenViaCepAnswersError() {
        server.expect(requestTo("https://viacep.test/ws/99999999/json/"))
                .andRespond(withSuccess("{\"erro\":true}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> adapter.findCep("99999-999"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void rejectsInvalidZipCodeWithoutCallingViaCep() {
        assertThatThrownBy(() -> adapter.findCep("123")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> adapter.findCep(null)).isInstanceOf(IllegalArgumentException.class);
        server.verify();
    }
}
