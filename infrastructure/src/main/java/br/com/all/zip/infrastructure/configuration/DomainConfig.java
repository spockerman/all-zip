package br.com.all.zip.infrastructure.configuration;

import br.com.all.zip.domain.address.StreetReconciliationPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition root das regras de domínio: o domínio não conhece o Spring.
 */
@Configuration
public class DomainConfig {

    @Bean
    public StreetReconciliationPolicy streetReconciliationPolicy() {
        return new StreetReconciliationPolicy();
    }
}
