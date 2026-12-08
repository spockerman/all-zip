package br.com.all.zip.infrastructure.adapter.out.ibge;

import br.com.all.zip.domain.cities.Municipality;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class IbgeMunicipalityAdapterTest {

    @Test
    void readsMunicipalitiesAndDerivesTheState() {
        var builder = RestClient.builder().baseUrl("https://ibge.test/municipios");
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://ibge.test/municipios")).andRespond(withSuccess("""
                [{"id":3534401,"nome":"Osasco","microrregiao":{"id":35061}},
                 {"id":3304557,"nome":"Rio de Janeiro"},
                 {"id":9904557,"nome":"UF desconhecida"},
                 {"id":123,"nome":"Código curto"},
                 {"id":null,"nome":"Sem código"}]
                """, MediaType.APPLICATION_JSON));

        var municipalities = new IbgeMunicipalityAdapter(builder.build()).fetchAll();

        assertThat(municipalities).containsExactly(
                new Municipality("3534401", "Osasco", "SP"),
                new Municipality("3304557", "Rio de Janeiro", "RJ"));
    }

    @Test
    void emptyBodyGivesEmptyList() {
        var builder = RestClient.builder().baseUrl("https://ibge.test/municipios");
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://ibge.test/municipios"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertThat(new IbgeMunicipalityAdapter(builder.build()).fetchAll()).isEmpty();
    }
}
