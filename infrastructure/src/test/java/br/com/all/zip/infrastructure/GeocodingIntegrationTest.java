package br.com.all.zip.infrastructure;

import br.com.all.zip.Main;
import br.com.all.zip.application.addressnumber.CnefeAddressImportReport;
import br.com.all.zip.application.addressnumber.NewZipCodesReport;
import br.com.all.zip.application.addressnumber.port.in.CreateZipCodesFromCnefeUseCase;
import br.com.all.zip.application.addressnumber.port.in.ImportCnefeAddressesUseCase;
import br.com.all.zip.domain.viaCep.ViaCepLookupPort;
import br.com.all.zip.infrastructure.adapter.out.cnefe.CnefeCsvReader;
import org.junit.jupiter.api.BeforeEach;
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

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.lessThan;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Carga de uma amostra do CNEFE e geocodificação por número (aceite da etapa 3).
 */
@SpringBootTest(classes = Main.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import({PostgisTestcontainer.class, ServiceTokenMockMvc.class})
@Sql(scripts = "/seed-osasco.sql")
@Sql(statements = "TRUNCATE address_numbers, address_points, zip_codes, legacy_address_searchs, districts, cities, states",
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class GeocodingIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private ImportCnefeAddressesUseCase importAddresses;

    @Autowired
    private CreateZipCodesFromCnefeUseCase createZipCodes;

    @MockitoBean
    private ViaCepLookupPort viaCep;

    private CnefeAddressImportReport report;

    @BeforeEach
    void loadCnefeSample() throws Exception {
        var file = Path.of(getClass().getResource("/cnefe-osasco.csv").toURI());
        try (var addresses = new CnefeCsvReader(StandardCharsets.UTF_8).readAddresses(file)) {
            report = importAddresses.importAddresses(addresses);
        }
    }

    @Test
    void zipCodesThatOnlyExistInCnefeAreCreatedOnce() throws Exception {
        assertThat(createZipCodes.createMissingZipCodes()).isEqualTo(new NewZipCodesReport(1, 0, 1, 0));

        jdbc.sql("UPDATE cities SET ibge_code = '3534401' WHERE id = 9924").update();
        var file = Path.of(getClass().getResource("/cnefe-osasco.csv").toURI());
        try (var addresses = new CnefeCsvReader(StandardCharsets.UTF_8).readAddresses(file)) {
            importAddresses.importAddresses(addresses);
        }
        assertThat(createZipCodes.createMissingZipCodes()).isEqualTo(new NewZipCodesReport(1, 1, 0, 0));
        assertThat(createZipCodes.createMissingZipCodes()).isEqualTo(new NewZipCodesReport(0, 0, 0, 0));

        mvc.perform(get("/api/v1/zip-codes/99999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.street").value("Rua Fora da Base"))
                .andExpect(jsonPath("$.streetSource").value("CNEFE"))
                .andExpect(jsonPath("$.district").doesNotExist())
                .andExpect(jsonPath("$.city.name").value("Osasco"))
                .andExpect(jsonPath("$.ddd").value(11))
                .andExpect(jsonPath("$.location.source").value("CNEFE"))
                .andExpect(jsonPath("$.location.latitude").value(closeTo(-23.54, 0.00001)))
                // 99999-999 é faixa do RS: o CEP fica na base, mas marcado como suspeito
                .andExpect(jsonPath("$.suspect").value(true));
        mvc.perform(get("/api/v1/geocode").param("zipCode", "99999999").param("number", "10"))
                .andExpect(jsonPath("$.location.precision").value("ADDRESS"));
    }

    @Test
    void importSkipsInvalidRowsLinksTheCityAndIsIdempotent() throws Exception {
        assertThat(report.saved()).isEqualTo(6);
        assertThat(report.withNumber()).isEqualTo(5);
        assertThat(jdbc.sql("SELECT count(*) FROM address_numbers WHERE city_id IS NULL").query(Long.class).single())
                .isEqualTo(6);

        jdbc.sql("UPDATE cities SET ibge_code = '3534401' WHERE id = 9924").update();
        var file = Path.of(getClass().getResource("/cnefe-osasco.csv").toURI());
        try (var addresses = new CnefeCsvReader(StandardCharsets.UTF_8).readAddresses(file)) {
            importAddresses.importAddresses(addresses);
        }
        assertThat(jdbc.sql("SELECT count(*) FROM address_numbers").query(Long.class).single()).isEqualTo(6);
        assertThat(jdbc.sql("SELECT count(*) FROM address_numbers WHERE city_id = 9924").query(Long.class).single())
                .isEqualTo(6);
        var row = jdbc.sql("SELECT street_full || '|' || coalesce(number::text, '-') || '|' || number_modifier "
                        + "FROM address_numbers WHERE cnefe_id = 900005").query(String.class).single();
        assertThat(row).isEqualTo("RUA FELIPE ANTONIO DE SOUZA|-|SN");
        assertThat(jdbc.sql("SELECT number_modifier FROM address_numbers WHERE cnefe_id = 900002")
                .query(String.class).single())
                .isEqualTo("PORTAO DE FERRO AO LADO DA PORTEIRA DE MADEIRA - APTO 2");
    }

    @Test
    void existingNumberIsAddress() throws Exception {
        mvc.perform(get("/api/v1/geocode").param("zipCode", "06010-010").param("number", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value("100"))
                .andExpect(jsonPath("$.location.precision").value("ADDRESS"))
                .andExpect(jsonPath("$.location.source").value("CNEFE"))
                .andExpect(jsonPath("$.location.latitude").value(closeTo(-23.53001, 0.00001)))
                .andExpect(jsonPath("$.address.zipCode").value("06010-010"))
                .andExpect(jsonPath("$.address.location.precision").value("ADDRESS"))
                .andExpect(jsonPath("$.address.location.source").value("CNEFE"))
                .andExpect(jsonPath("$.address.location.latitude").value(closeTo(-23.53001, 0.00001)))
                .andExpect(jsonPath("$.distanceMeters").doesNotExist());
    }

    @Test
    void numberBetweenTwoExistingOnesIsInterpolated() throws Exception {
        mvc.perform(get("/api/v1/geocode").param("zipCode", "06010010").param("number", "150"))
                .andExpect(jsonPath("$.location.precision").value("INTERPOLATED"))
                .andExpect(jsonPath("$.location.latitude").value(closeTo(-23.53050, 0.00002)))
                .andExpect(jsonPath("$.location.longitude").value(closeTo(-46.77700, 0.00002)));
    }

    @Test
    void numberOutsideKnownRangeIsStreetAndOtherZipCodeIsZipCode() throws Exception {
        mvc.perform(get("/api/v1/geocode").param("zipCode", "06010-010").param("number", "999"))
                .andExpect(jsonPath("$.location.precision").value("STREET"));
        mvc.perform(get("/api/v1/geocode").param("zipCode", "06010-030").param("number", "10"))
                .andExpect(jsonPath("$.location.precision").value("ZIP_CODE"))
                .andExpect(jsonPath("$.location.source").value("LEGACY_SEED"));
    }

    @Test
    void confirmedPointWins() throws Exception {
        mvc.perform(post("/api/v1/address-points").contentType(MediaType.APPLICATION_JSON).content("""
                        {"zipCode":"06010-010","number":"100","latitude":-23.6,"longitude":-46.6}
                        """))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/v1/geocode").param("zipCode", "06010-010").param("number", "100"))
                .andExpect(jsonPath("$.location.precision").value("MANUAL"))
                .andExpect(jsonPath("$.location.latitude").value(-23.6))
                .andExpect(jsonPath("$.address.location.precision").value("MANUAL"))
                .andExpect(jsonPath("$.address.location.latitude").value(-23.6));
    }

    @Test
    void geocodeErrors() throws Exception {
        mvc.perform(get("/api/v1/geocode").param("zipCode", "06010-020").param("number", "1"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/api/v1/geocode").param("zipCode", "00000-000"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/geocode").param("zipCode", "abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void reverseOfACnefePointGivesTheSameAddress() throws Exception {
        mvc.perform(get("/api/v1/reverse").param("lat", "-23.5310000").param("lon", "-46.7780000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value("200"))
                .andExpect(jsonPath("$.location.precision").value("ADDRESS"))
                .andExpect(jsonPath("$.distanceMeters").value(0))
                .andExpect(jsonPath("$.address.zipCode").value("06010-010"));
    }

    @Test
    void reverseIgnoresBuildingsOfZipCodesOutsideTheBase() throws Exception {
        mvc.perform(get("/api/v1/reverse").param("lat", "-23.5400000").param("lon", "-46.7900000"))
                .andExpect(jsonPath("$.location.precision").value("ZIP_CODE"))
                .andExpect(jsonPath("$.distanceMeters").value(lessThan(5000)));
    }
}
