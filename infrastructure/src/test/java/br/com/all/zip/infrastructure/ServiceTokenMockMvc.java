package br.com.all.zip.infrastructure;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Nos testes de API, toda requisição leva o token de uma conta de serviço com {@code read} e
 * {@code write}. As regras de acesso em si são testadas em {@link SecurityIntegrationTest}.
 */
@TestConfiguration
public class ServiceTokenMockMvc {

    @Bean
    MockMvcBuilderCustomizer serviceToken() {
        return builder -> builder.defaultRequest(get("/").with(jwt()
                .jwt(token -> token.subject("service-account-ecitizen-svc").claim("azp", "ecitizen-svc"))
                .authorities(new SimpleGrantedAuthority("read"), new SimpleGrantedAuthority("write"))));
    }
}
