package br.com.all.zip.application.city.port.in;

import br.com.all.zip.domain.cities.City;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;

public interface SearchCitiesUseCase {
    PageResult<City> search(Integer stateId, String nameQuery, PageQuery page);
}
