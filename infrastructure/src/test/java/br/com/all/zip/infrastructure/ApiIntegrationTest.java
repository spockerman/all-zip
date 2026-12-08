package br.com.all.zip.infrastructure;

import br.com.all.zip.Main;
import br.com.all.zip.domain.viaCep.ViaCepAddress;
import br.com.all.zip.domain.viaCep.ViaCepLookupPort;
import br.com.all.zip.domain.viaCep.ViaCepUnavailableException;
import br.com.all.zip.domain.zipcode.ZipCode;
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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = Main.class)
@AutoConfigureMockMvc
@Import(PostgisTestcontainer.class)
@Sql(scripts = "/seed-osasco.sql")
@Sql(statements = "TRUNCATE address_points, zip_codes, legacy_address_searchs, districts, cities, states",
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class ApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @MockitoBean
    private ViaCepLookupPort viaCep;

    @Test
    void migrationsEnablePostgisAndUnaccent() {
        var extensions = jdbc.sql("SELECT extname FROM pg_extension").query(String.class).list();
        assertThat(extensions).contains("postgis", "unaccent");
    }

    @Test
    void legacyImportKeepsOneRowPerZipCodeAndSplitsCorreiosDetail() {
        assertThat(jdbc.sql("SELECT count(*) FROM zip_codes").query(Long.class).single()).isEqualTo(4);
        var row = jdbc.sql("SELECT id || '|' || street || '|' || street_detail FROM zip_codes WHERE code = '06010030'")
                .query(String.class).single();
        assertThat(row).isEqualTo("44278|Rua Direita|lado par");
    }

    @Test
    void findsZipCodeWithOrWithoutHyphen() throws Exception {
        for (var cep : new String[]{"06010-010", "06010010"}) {
            mvc.perform(get("/api/v1/zip-codes/{cep}", cep))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.zipCode").value("06010-010"))
                    .andExpect(jsonPath("$.street").value("Rua Felipe Ant"))
                    .andExpect(jsonPath("$.streetSource").value("LEGACY_SEED"))
                    .andExpect(jsonPath("$.district.name").value("Centro"))
                    .andExpect(jsonPath("$.city.name").value("Osasco"))
                    .andExpect(jsonPath("$.state.ibgeCode").value("35"))
                    .andExpect(jsonPath("$.state.initials").value("SP"))
                    .andExpect(jsonPath("$.ddd").value(11))
                    .andExpect(jsonPath("$.location.latitude").value(-23.5298563))
                    .andExpect(jsonPath("$.location.longitude").value(-46.7751999))
                    .andExpect(jsonPath("$.location.precision").value("ZIP_CODE"));
        }
    }

    @Test
    void zipCodeWithoutCoordinatesOrKnownDistrict() throws Exception {
        mvc.perform(get("/api/v1/zip-codes/06010-020"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.location").doesNotExist());
        mvc.perform(get("/api/v1/zip-codes/06401-010"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.district").doesNotExist());
    }

    @Test
    void unknownZipCodeIsProblem404() throws Exception {
        mvc.perform(get("/api/v1/zip-codes/00000-000"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Not found"))
                .andExpect(jsonPath("$.detail").value("Zip code 00000-000 not found."));
    }

    @Test
    void invalidZipCodeIsProblem400() throws Exception {
        mvc.perform(get("/api/v1/zip-codes/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void reconcileUpdatesStreetFromViaCep() throws Exception {
        given(viaCep.findByZipCode(ZipCode.of("06010010"))).willReturn(Optional.of(new ViaCepAddress(
                "06010-010", "Rua Felipe Antônio", "", "Centro", "Osasco", "SP", "São Paulo", "Sudeste",
                "3534401", "", "11", "")));

        mvc.perform(post("/api/v1/zip-codes/06010-010/reconcile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.street").value("Rua Felipe Antônio"))
                .andExpect(jsonPath("$.streetSource").value("VIACEP"));

        mvc.perform(get("/api/v1/zip-codes/06010-010"))
                .andExpect(jsonPath("$.street").value("Rua Felipe Antônio"));
    }

    @Test
    void reconcileWithViaCepDownIs502() throws Exception {
        given(viaCep.findByZipCode(ZipCode.of("06010010")))
                .willThrow(new ViaCepUnavailableException("timeout", null));

        mvc.perform(post("/api/v1/zip-codes/06010010/reconcile"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void getDoesNotCallViaCep() throws Exception {
        mvc.perform(get("/api/v1/zip-codes/06010-010")).andExpect(status().isOk());
        org.mockito.Mockito.verifyNoInteractions(viaCep);
    }

    @Test
    void listsAndFindsStates() throws Exception {
        mvc.perform(get("/api/v1/states"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].initials").value("RJ"))
                .andExpect(jsonPath("$[1].ibgeCode").value("35"));
        mvc.perform(get("/api/v1/states/26"))
                .andExpect(jsonPath("$.name").value("São Paulo"));
        mvc.perform(get("/api/v1/states/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchesCitiesWithoutAccentAndPaginates() throws Exception {
        mvc.perform(get("/api/v1/cities").param("q", "SAO pa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].name").value("São Paulo"));
        mvc.perform(get("/api/v1/cities").param("stateId", "26").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].name").value("São Paulo"));
        mvc.perform(get("/api/v1/cities").param("q", "100%"))
                .andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/v1/cities").param("size", "1000"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/cities").param("stateId", "x"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void findsCity() throws Exception {
        mvc.perform(get("/api/v1/cities/9924"))
                .andExpect(jsonPath("$.name").value("Osasco"))
                .andExpect(jsonPath("$.state.initials").value("SP"));
        mvc.perform(get("/api/v1/cities/1"))
                .andExpect(status().isNotFound());
    }

    @Test
    void savesAddressPoint() throws Exception {
        mvc.perform(post("/api/v1/address-points")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"zipCodeId":44276,"zipCode":"06010-010","number":" 120 ","complement":"Casa 2",
                                 "latitude":"-23.529856","longitude":"-46.775200"}
                                """))
                .andExpect(status().isCreated());

        var row = jdbc.sql("SELECT number_norm || '|' || complement_norm || '|' || latitude::text FROM address_points")
                .query(String.class).single();
        assertThat(row).isEqualTo("120|casa 2|-23.529856");
    }

    @Test
    void addressPointForUnknownZipCodeIsConflict() throws Exception {
        mvc.perform(post("/api/v1/address-points")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"zipCodeId":1,"zipCode":"00000-000","number":"1"}
                                """))
                .andExpect(status().isConflict());
    }
}
