package br.com.all.zip.infrastructure.adapter.out.ibge;

import br.com.all.zip.domain.cities.Municipality;
import br.com.all.zip.domain.cities.MunicipalityCatalogPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Lista de municípios da API de localidades do IBGE. A UF sai dos dois primeiros dígitos do
 * código do município, que são o código IBGE da UF.
 */
@Component
public class IbgeMunicipalityAdapter implements MunicipalityCatalogPort {

    static final Map<String, String> STATE_BY_CODE = Map.ofEntries(
            Map.entry("11", "RO"), Map.entry("12", "AC"), Map.entry("13", "AM"), Map.entry("14", "RR"),
            Map.entry("15", "PA"), Map.entry("16", "AP"), Map.entry("17", "TO"), Map.entry("21", "MA"),
            Map.entry("22", "PI"), Map.entry("23", "CE"), Map.entry("24", "RN"), Map.entry("25", "PB"),
            Map.entry("26", "PE"), Map.entry("27", "AL"), Map.entry("28", "SE"), Map.entry("29", "BA"),
            Map.entry("31", "MG"), Map.entry("32", "ES"), Map.entry("33", "RJ"), Map.entry("35", "SP"),
            Map.entry("41", "PR"), Map.entry("42", "SC"), Map.entry("43", "RS"), Map.entry("50", "MS"),
            Map.entry("51", "MT"), Map.entry("52", "GO"), Map.entry("53", "DF"));

    private final RestClient client;

    public IbgeMunicipalityAdapter(@Qualifier("ibgeRestClient") RestClient client) {
        this.client = client;
    }

    @Override
    public List<Municipality> fetchAll() {
        var items = client.get().retrieve().body(new ParameterizedTypeReference<List<IbgeMunicipality>>() { });
        if (items == null) {
            return List.of();
        }
        return items.stream()
                .filter(i -> i.id() != null && i.nome() != null)
                .map(i -> {
                    var code = String.valueOf(i.id());
                    var uf = code.length() == 7 ? STATE_BY_CODE.get(code.substring(0, 2)) : null;
                    return uf == null ? null : new Municipality(code, i.nome(), uf);
                })
                .filter(Objects::nonNull)
                .toList();
    }

    record IbgeMunicipality(Long id, String nome) {
    }
}
