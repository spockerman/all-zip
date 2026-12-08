package br.com.all.zip.application.city.port.in;

import br.com.all.zip.domain.cities.City;

public interface FindCityUseCase {
    City find(Integer id);
}
