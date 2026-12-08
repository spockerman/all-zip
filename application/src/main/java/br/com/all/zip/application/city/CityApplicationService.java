package br.com.all.zip.application.city;

import br.com.all.zip.application.city.port.in.FindCityUseCase;
import br.com.all.zip.application.city.port.in.ImportMunicipalityCodesUseCase;
import br.com.all.zip.application.city.port.in.SearchCitiesUseCase;
import br.com.all.zip.domain.cities.City;
import br.com.all.zip.domain.cities.CityRepository;
import br.com.all.zip.domain.cities.Municipality;
import br.com.all.zip.domain.cities.MunicipalityCatalogPort;
import br.com.all.zip.domain.cities.MunicipalityMatcher;
import br.com.all.zip.domain.exception.CityNotFoundException;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;

import java.util.HashSet;
import java.util.Objects;

public class CityApplicationService implements FindCityUseCase, SearchCitiesUseCase, ImportMunicipalityCodesUseCase {

    private final CityRepository repository;
    private final MunicipalityCatalogPort catalog;

    public CityApplicationService(CityRepository repository, MunicipalityCatalogPort catalog) {
        this.repository = repository;
        this.catalog = catalog;
    }

    @Override
    public City find(Integer id) {
        return repository.findById(id).orElseThrow(() -> new CityNotFoundException(id));
    }

    @Override
    public PageResult<City> search(Integer stateId, String nameQuery, PageQuery page) {
        return repository.search(stateId, nameQuery == null || nameQuery.isBlank() ? null : nameQuery.strip(), page);
    }

    @Override
    public MunicipalityImportReport importCodes() {
        var municipalities = catalog.fetchAll();
        var matcher = new MunicipalityMatcher(municipalities);
        var usedCodes = new HashSet<String>();
        int matched = 0;
        for (var city : repository.findAll()) {
            var municipality = matcher.match(city);
            if (municipality.isEmpty() || !usedCodes.add(municipality.get().ibgeCode())) {
                continue;
            }
            matched++;
            if (!Objects.equals(city.ibgeCode(), municipality.get().ibgeCode())) {
                repository.updateIbgeCode(city.id(), municipality.get().ibgeCode());
            }
        }
        var missing = municipalities.stream()
                .filter(m -> !usedCodes.contains(m.ibgeCode()))
                .map(m -> m.name() + "/" + m.stateInitials() + " (" + m.ibgeCode() + ")")
                .sorted()
                .toList();
        return new MunicipalityImportReport(municipalities.size(), matched, missing);
    }
}
