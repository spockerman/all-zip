package br.com.all.zip.infrastructure.adapter.out.viacep;

import br.com.all.zip.domain.viaCep.ViaCepAddress;
import br.com.all.zip.domain.viaCep.ViaCepLookupPort;
import br.com.all.zip.domain.viaCep.ViaCepUnavailableException;
import br.com.all.zip.domain.zipcode.ZipCode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

@Component
public class ViaCepAdapter implements ViaCepLookupPort {

    private final RestClient client;

    public ViaCepAdapter(@Qualifier("viaCepRestClient") RestClient client) {
        this.client = client;
    }

    @Override
    public Optional<ViaCepAddress> findByZipCode(ZipCode zipCode) {
        ViaCepResponse dto;
        try {
            dto = client.get()
                    .uri("/{cep}/json/", zipCode.digits())
                    .retrieve()
                    .body(ViaCepResponse.class);
        } catch (HttpClientErrorException.BadRequest | HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new ViaCepUnavailableException("ViaCEP did not answer for " + zipCode, e);
        }
        if (dto == null || Boolean.TRUE.equals(dto.erro()) || "true".equals(String.valueOf(dto.erro()))) {
            return Optional.empty();
        }
        return Optional.of(new ViaCepAddress(dto.cep(), dto.logradouro(), dto.unidade(), dto.bairro(),
                dto.localidade(), dto.uf(), dto.estado(), dto.regiao(), dto.ibge(), dto.gia(), dto.ddd(),
                dto.siafi()));
    }

    record ViaCepResponse(String cep, String logradouro, String unidade, String bairro, String localidade,
                          String uf, String estado, String regiao, String ibge, String gia, String ddd,
                          String siafi, Object erro) {
    }
}
