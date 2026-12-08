package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.application.city.port.in.FindCityUseCase;
import br.com.all.zip.application.city.port.in.SearchCitiesUseCase;
import br.com.all.zip.domain.cities.City;
import br.com.all.zip.domain.page.PageQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cities")
public class CityController {

    private final FindCityUseCase findCity;
    private final SearchCitiesUseCase searchCities;

    public CityController(FindCityUseCase findCity, SearchCitiesUseCase searchCities) {
        this.findCity = findCity;
        this.searchCities = searchCities;
    }

    @GetMapping
    public PageResponse<CityResponse> search(@RequestParam(required = false) Integer stateId,
                                             @RequestParam(required = false) String q,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "50") int size) {
        return PageResponse.from(searchCities.search(stateId, q, new PageQuery(page, size)).map(CityResponse::from));
    }

    @GetMapping("/{id}")
    public CityResponse find(@PathVariable Integer id) {
        return CityResponse.from(findCity.find(id));
    }

    public record CityResponse(Integer id, String ibgeCode, String name, String slug, StateRef state) {
        static CityResponse from(City c) {
            return new CityResponse(c.id(), c.ibgeCode(), c.name(), c.slug(),
                    new StateRef(c.stateId(), c.stateInitials(), c.stateName()));
        }
    }

    public record StateRef(Integer id, String initials, String name) {
    }
}
