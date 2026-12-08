package br.com.all.zip.application.zipcode.port.in;

import br.com.all.zip.domain.geo.Located;
import br.com.all.zip.domain.geo.NearbyQuery;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;

public interface FindNearbyZipCodesUseCase {
    PageResult<Located<ZipCodeAddress>> findNearby(NearbyQuery query, PageQuery page);
}
