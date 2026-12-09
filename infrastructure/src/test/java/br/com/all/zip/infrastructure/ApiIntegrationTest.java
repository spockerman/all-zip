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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = Main.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import({PostgisTestcontainer.class, ServiceTokenMockMvc.class})
@Sql(scripts = "/seed-osasco.sql")
@Sql(statements = "TRUNCATE address_numbers, address_points, zip_codes, legacy_address_searchs, districts, cities, states",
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
        assertThat(extensions).contains("postgis", "unaccent", "pg_trgm");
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
                    .andExpect(jsonPath("$.suspect").value(false))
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
    void savesAndReadsAddressPoint() throws Exception {
        mvc.perform(post("/api/v1/address-points")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"zipCode":"06010010","number":" 120 ","complement":"Casa 2",
                                 "latitude":-23.529856,"longitude":-46.7752,"sourceSystem":"ecitizen"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith(
                        "/api/v1/address-points?zipCode=06010010&number=120")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.zipCode").value("06010-010"))
                .andExpect(jsonPath("$.number").value("120"))
                .andExpect(jsonPath("$.location.latitude").value(-23.529856))
                .andExpect(jsonPath("$.location.precision").value("MANUAL"))
                .andExpect(jsonPath("$.sourceSystem").value("ecitizen"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        mvc.perform(get("/api/v1/address-points").param("zipCode", "06010-010").param("number", "120"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].complement").value("Casa 2"));
        mvc.perform(get("/api/v1/address-points").param("zipCode", "06010-010").param("number", "121"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void sameAddressPointTwiceIsConflict() throws Exception {
        var body = """
                {"zipCode":"06010-010","number":"120","complement":"casa 2","latitude":-23.5,"longitude":-46.7}
                """;
        mvc.perform(post("/api/v1/address-points").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/address-points").contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("casa 2", " CASA 2 ")))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidAddressPoints() throws Exception {
        mvc.perform(post("/api/v1/address-points").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"zipCode":"00000-000","number":"1","latitude":-23.5,"longitude":-46.7}
                                """))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/address-points").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"zipCode":"06010-010","number":"1"}
                                """))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/address-points").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/api/v1/address-points"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void searchesStreetsByWordsWithoutAccents() throws Exception {
        mvc.perform(get("/api/v1/streets").param("q", "DUQUE caxías"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].street").value("Rua Duque de Caxias"));
        mvc.perform(get("/api/v1/streets").param("q", "duque caxias").param("cityId", "9870"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].zipCode").value("06401-010"));
        mvc.perform(get("/api/v1/streets").param("q", "felipe").param("size", "1"))
                .andExpect(jsonPath("$.items[0].zipCode").value("06010-010"))
                .andExpect(jsonPath("$.size").value(1));
        mvc.perform(get("/api/v1/streets").param("q", "inexistente"))
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void streetSearchNeedsText() throws Exception {
        mvc.perform(get("/api/v1/streets").param("q", "ru"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/streets"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reverseGivesNearestZipCodeWithDistance() throws Exception {
        mvc.perform(get("/api/v1/reverse").param("lat", "-23.52986").param("lon", "-46.77520"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address.zipCode").value("06010-010"))
                .andExpect(jsonPath("$.address.location.precision").value("ZIP_CODE"))
                .andExpect(jsonPath("$.distanceMeters").value(0));
    }

    @Test
    void reverseFarFromEverythingIs404() throws Exception {
        mvc.perform(get("/api/v1/reverse").param("lat", "-3.1").param("lon", "-60.0"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/api/v1/reverse").param("lat", "-91").param("lon", "-46"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nearbyListsZipCodesByDistance() throws Exception {
        mvc.perform(get("/api/v1/addresses/nearby").param("lat", "-23.5298563").param("lon", "-46.7751999")
                        .param("radius", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].address.zipCode").value("06010-010"))
                .andExpect(jsonPath("$.items[1].address.zipCode").value("06010-030"))
                .andExpect(jsonPath("$.items[1].distanceMeters").value(org.hamcrest.Matchers.both(
                        org.hamcrest.Matchers.greaterThan(400)).and(org.hamcrest.Matchers.lessThan(700))));
        mvc.perform(get("/api/v1/addresses/nearby").param("lat", "-23.5").param("lon", "-46.7")
                        .param("radius", "6000"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void healthAndInfoForTheOtherSystems() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/info"))
                .andExpect(jsonPath("$.app.name").value("all-zip"));
        // Outros endpoints do actuator não são expostos nem liberados pela segurança.
        mvc.perform(get("/actuator/env"))
                .andExpect(status().isForbidden());
    }
}
