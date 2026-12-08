package br.com.all.zip.domain.zipcode;

import br.com.all.zip.domain.geo.Located;
import br.com.all.zip.domain.geo.NearbyQuery;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ZipCodeRepository {

    Optional<ZipCodeAddress> findByZipCode(ZipCode zipCode);

    List<ZipCodeAddress> findByZipCodes(Collection<ZipCode> zipCodes);

    /** CEPs cujo logradouro ainda vem da fonte informada, em ordem de CEP. */
    List<ZipCode> findZipCodesByStreetSource(DataSource source, int limit);

    void updateStreet(Integer id, String street, String streetDetail, DataSource source);

    /** Cria os CEPs que ainda não existem; o DDD vem dos outros CEPs da cidade. Devolve quantos criou. */
    int insertNew(List<NewZipCode> zipCodes);

    /** Logradouros que contêm todas as palavras, os mais parecidos com o texto primeiro. */
    PageResult<ZipCodeAddress> searchStreets(StreetQuery query, PageQuery page);

    /** CEP com coordenada mais próximo do ponto, até a distância máxima. */
    Optional<Located<ZipCodeAddress>> findNearest(GeoPoint point, int maxDistanceMeters);

    /** CEPs com coordenada dentro do raio, do mais perto ao mais longe. */
    PageResult<Located<ZipCodeAddress>> findNearby(NearbyQuery query, PageQuery page);
}
