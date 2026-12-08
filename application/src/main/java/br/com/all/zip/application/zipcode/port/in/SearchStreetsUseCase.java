package br.com.all.zip.application.zipcode.port.in;

import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;

public interface SearchStreetsUseCase {
    PageResult<ZipCodeAddress> searchStreets(String text, Integer cityId, PageQuery page);
}
