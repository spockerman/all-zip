package br.com.all.zip.domain.addressnumber;

import br.com.all.zip.domain.geo.Located;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AddressNumberRepository {

    /** Grava ou atualiza pelo COD_UNICO_ENDERECO; devolve quantos foram gravados. */
    int upsert(List<CnefeAddress> batch);

    /** Centro dos pontos do imóvel (níveis 1 a 3) com esse CEP e número. */
    Optional<GeoPoint> findBuilding(ZipCode zipCode, int number);

    /** Números mais próximos abaixo e acima, do mesmo lado (paridade), com ponto do imóvel. */
    Neighbors findNeighbors(ZipCode zipCode, int number);

    /** Centro dos endereços do CEP (níveis 1 a 4). */
    Optional<GeoPoint> findZipCodeCenter(ZipCode zipCode);

    /** Endereço com número mais próximo, cujo CEP existe na base, até a distância máxima. */
    Optional<Located<NumberedAddress>> findNearest(GeoPoint point, int maxDistanceMeters);

    /** CEPs que aparecem nos endereços do CNEFE e não existem na base de CEPs, em ordem. */
    List<ZipCode> findZipCodesMissingFromBase();

    /** Resumo dos endereços de cada CEP pedido (cidade, logradouros e centro). */
    List<CnefeZipCodeSummary> summarize(Collection<ZipCode> zipCodes);

    record Neighbors(Optional<NumberedPoint> lower, Optional<NumberedPoint> upper) {
    }
}
