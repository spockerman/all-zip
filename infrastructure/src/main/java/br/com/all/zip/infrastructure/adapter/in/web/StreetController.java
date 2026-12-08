package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.application.zipcode.port.in.SearchStreetsUseCase;
import br.com.all.zip.domain.page.PageQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Busca parcial de logradouro: cada CEP é um trecho de rua, então o resultado é uma lista de CEPs.
 */
@RestController
@RequestMapping("/api/v1/streets")
public class StreetController {

    private final SearchStreetsUseCase searchStreets;

    public StreetController(SearchStreetsUseCase searchStreets) {
        this.searchStreets = searchStreets;
    }

    @GetMapping
    public PageResponse<ZipCodeResponse> search(@RequestParam String q,
                                                @RequestParam(required = false) Integer cityId,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(searchStreets.searchStreets(q, cityId, new PageQuery(page, size))
                .map(ZipCodeResponse::from));
    }
}
