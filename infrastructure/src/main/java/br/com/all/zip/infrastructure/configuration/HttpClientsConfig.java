package br.com.all.zip.infrastructure.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class HttpClientsConfig {

    @Bean
    public RestClient viaCepRestClient(RestClient.Builder builder,
                                       @Value("${all-zip.viacep.base-url}") String baseUrl,
                                       @Value("${all-zip.viacep.timeout}") Duration timeout) {
        return builder.clone().baseUrl(baseUrl).requestFactory(requestFactory(timeout)).build();
    }

    @Bean
    public RestClient ibgeRestClient(RestClient.Builder builder,
                                     @Value("${all-zip.ibge.municipalities-url}") String url,
                                     @Value("${all-zip.ibge.timeout}") Duration timeout) {
        return builder.clone().baseUrl(url).requestFactory(requestFactory(timeout)).build();
    }

    private static JdkClientHttpRequestFactory requestFactory(Duration timeout) {
        var httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        var factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(timeout);
        return factory;
    }
}
