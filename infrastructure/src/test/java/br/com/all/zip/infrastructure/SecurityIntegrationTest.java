package br.com.all.zip.infrastructure;

import br.com.all.zip.Main;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Regras de acesso: token do kerberos obrigatório, {@code read} para consultar, {@code write} para gravar. */
@SpringBootTest(classes = Main.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(PostgisTestcontainer.class)
@Sql(scripts = "/seed-osasco.sql")
@Sql(statements = "TRUNCATE address_numbers, address_points, zip_codes, legacy_address_searchs, districts, cities, states",
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class SecurityIntegrationTest {

    private static final String POINT = """
            {"zipCode":"06010-010","number":"7","latitude":-23.5,"longitude":-46.7,"sourceSystem":"ecitizen"}
            """;

    @Autowired
    private MockMvc mvc;

    @Test
    void withoutTokenIs401() throws Exception {
        mvc.perform(get("/api/v1/zip-codes/06010010")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/geocode").param("zipCode", "06010010")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/address-points").contentType(MediaType.APPLICATION_JSON).content(POINT))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void healthAndInfoAreOpen() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/info")).andExpect(status().isOk());
    }

    @Test
    void readRoleConsultsButDoesNotWrite() throws Exception {
        var reader = jwt().authorities(new SimpleGrantedAuthority("read"));
        mvc.perform(get("/api/v1/zip-codes/06010010").with(reader)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/geocode").param("zipCode", "06010010").with(reader)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/address-points").contentType(MediaType.APPLICATION_JSON).content(POINT)
                .with(reader)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/zip-codes/06010010/reconcile").with(reader)).andExpect(status().isForbidden());
    }

    @Test
    void tokenWithoutAllZipRolesIsForbidden() throws Exception {
        mvc.perform(get("/api/v1/zip-codes/06010010").with(jwt().authorities(new SimpleGrantedAuthority("other"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void writeRoleRecordsPoints() throws Exception {
        var writer = jwt().authorities(new SimpleGrantedAuthority("read"), new SimpleGrantedAuthority("write"));
        mvc.perform(post("/api/v1/address-points").contentType(MediaType.APPLICATION_JSON).content(POINT)
                .with(writer)).andExpect(status().isCreated());
    }
}
