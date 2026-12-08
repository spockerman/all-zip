package br.com.all.zip.domain.zipcode;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ZipCodeRepository {

    Optional<ZipCodeAddress> findByZipCode(ZipCode zipCode);

    List<ZipCodeAddress> findByZipCodes(Collection<ZipCode> zipCodes);

    /** CEPs cujo logradouro ainda vem da fonte informada, em ordem de CEP. */
    List<ZipCode> findZipCodesByStreetSource(DataSource source, int limit);

    void updateStreet(Integer id, String street, String streetDetail, DataSource source);
}
