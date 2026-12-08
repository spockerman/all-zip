package br.com.all.zip.domain.cities;

import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;

import java.util.List;
import java.util.Optional;

public interface CityRepository {

    Optional<City> findById(Integer id);

    /** Cidades por estado e parte do nome (sem acento e sem caixa), ambos opcionais. */
    PageResult<City> search(Integer stateId, String nameQuery, PageQuery page);

    List<City> findAll();

    void updateIbgeCode(Integer cityId, String ibgeCode);
}
