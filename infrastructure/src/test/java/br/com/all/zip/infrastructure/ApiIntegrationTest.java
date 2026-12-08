package br.com.all.zip.infrastructure;

import br.com.all.zip.Main;
import br.com.all.zip.domain.viaCep.ViaCepAddress;
import br.com.all.zip.domain.viaCep.ViaCepLookupPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = Main.class)
@AutoConfigureMockMvc
@Import(PostgisTestcontainer.class)
@Sql(scripts = "/seed-osasco.sql")
@Sql(statements = "TRUNCATE address_points, address_searchs, districts, cities, states",
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class ApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @MockitoBean
    private ViaCepLookupPort viaCep;

    @Test
    void flywayCreatesSchemaWithPostgis() {
        var postgis = jdbc.sql("SELECT extversion FROM pg_extension WHERE extname = 'postgis'")
                .query(String.class).optional();
        assertThat(postgis).isPresent();
    }

    @Test
    void listsAndFindsStates() throws Exception {
        mvc.perform(get("/state"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].initials").value("SP"));
        mvc.perform(get("/state/26"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("São Paulo"));
    }

    @Test
    void listsAndFindsCities() throws Exception {
        mvc.perform(get("/city"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/city/9924"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Osasco"))
                .andExpect(jsonPath("$.stateName").value("São Paulo"));
    }

    @Test
    void findsAddressByZipCode() throws Exception {
        mvc.perform(get("/address").param("zipCode", "06010-010"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(44276))
                .andExpect(jsonPath("$[0].cityName").value("Osasco"))
                .andExpect(jsonPath("$[0].districtName").value("Centro"))
                .andExpect(jsonPath("$[0].latitude").value("-23.5298563"));
    }

    @Test
    void findsAddressesByStreetName() throws Exception {
        mvc.perform(get("/address").param("address", "Rua Duque de Caxias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void savesAddressPointWithNumericCoordinates() throws Exception {
        mvc.perform(post("/address-point")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"addressId":44276,"number":" 120 ","complement":"Casa 2",
                                 "postalCode":"06010-010","latitude":"-23.529856","longitude":"-46.775200"}
                                """))
                .andExpect(status().isCreated());

        var row = jdbc.sql("SELECT number_norm, complement_norm, latitude::text AS lat FROM address_points")
                .query((rs, n) -> rs.getString("number_norm") + "|" + rs.getString("complement_norm")
                        + "|" + rs.getString("lat"))
                .single();
        assertThat(row).isEqualTo("120|casa 2|-23.529856");
    }

    @Test
    void reconcilesStreetWithViaCep() throws Exception {
        given(viaCep.findCep("06010-010")).willReturn(new ViaCepAddress("06010-010", "Rua Felipe Antônio",
                "", "Centro", "Osasco", "SP", "São Paulo", "Sudeste", "3534401", "", "11", ""));

        mvc.perform(get("/address").param("cep", "06010-010"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].address").value("Rua Felipe Antônio"));

        var street = jdbc.sql("SELECT address FROM address_searchs WHERE id = 44276").query(String.class).single();
        assertThat(street).isEqualTo("Rua Felipe Antônio");
    }
}
