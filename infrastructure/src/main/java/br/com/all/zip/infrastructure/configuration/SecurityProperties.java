package br.com.all.zip.infrastructure.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Token aceito pela API: emitido pelo realm {@code plataforma} do kerberos para o audience
 * do all-zip (ADR 0005 do kerberos).
 *
 * @param issuer    emissor esperado no token (URL pública do Keycloak)
 * @param jwkSetUri onde buscar as chaves públicas (pode ser o endereço interno do Keycloak)
 * @param audience  audience exigido; as roles vêm de {@code resource_access.<audience>.roles}
 */
@ConfigurationProperties("all-zip.security")
public record SecurityProperties(String issuer, String jwkSetUri, String audience) {
}
