package br.com.all.zip.infrastructure.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityConfigTest {

    private static final SecurityProperties PROPS = new SecurityProperties(
            "http://localhost:8080/realms/plataforma", "http://unused/certs", "all-zip-api");

    private static Jwt token(String issuer, List<String> audience, Map<String, Object> resourceAccess) {
        var builder = Jwt.withTokenValue("t").header("alg", "RS256")
                .issuer(issuer).audience(audience)
                .issuedAt(Instant.now().minusSeconds(10)).expiresAt(Instant.now().plusSeconds(300));
        if (resourceAccess != null) {
            builder.claim("resource_access", resourceAccess);
        }
        return builder.build();
    }

    @Test
    void acceptsTokenOfTheRightIssuerAndAudience() {
        var jwt = token(PROPS.issuer(), List.of("all-zip-api", "account"), null);
        assertThat(SecurityConfig.validator(PROPS).validate(jwt).hasErrors()).isFalse();
    }

    @Test
    void rejectsTokenForAnotherAudience() {
        var jwt = token(PROPS.issuer(), List.of("ecitizen-api"), null);
        assertThat(SecurityConfig.validator(PROPS).validate(jwt).hasErrors()).isTrue();
    }

    @Test
    void rejectsTokenFromAnotherRealm() {
        var jwt = token("http://localhost:8080/realms/ecitizen", List.of("all-zip-api"), null);
        assertThat(SecurityConfig.validator(PROPS).validate(jwt).hasErrors()).isTrue();
    }

    @Test
    void rolesComeFromTheApiClientOnly() {
        var jwt = token(PROPS.issuer(), List.of("all-zip-api"), Map.of(
                "all-zip-api", Map.of("roles", List.of("read", "write")),
                "account", Map.of("roles", List.of("manage-account"))));
        assertThat(SecurityConfig.rolesOf("all-zip-api").convert(jwt))
                .extracting(GrantedAuthority::getAuthority).containsExactlyInAnyOrder("read", "write");
    }

    @Test
    void noRolesWhenTheClaimIsMissing() {
        assertThat(SecurityConfig.rolesOf("all-zip-api").convert(token(PROPS.issuer(), List.of("all-zip-api"), null)))
                .isEmpty();
        assertThat(SecurityConfig.rolesOf("all-zip-api").convert(token(PROPS.issuer(), List.of("all-zip-api"),
                Map.of("all-zip-api", Map.of())))).isEmpty();
    }
}
