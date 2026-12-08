package br.com.all.zip.application.zipcode;

import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import br.com.all.zip.domain.zipcode.ZipCodeRepository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

class InMemoryZipCodeRepository implements ZipCodeRepository {

    final Map<String, ZipCodeAddress> byCode = new TreeMap<>();
    int updates;

    InMemoryZipCodeRepository add(ZipCodeAddress address) {
        byCode.put(address.zipCode().digits(), address);
        return this;
    }

    @Override
    public Optional<ZipCodeAddress> findByZipCode(ZipCode zipCode) {
        return Optional.ofNullable(byCode.get(zipCode.digits()));
    }

    @Override
    public List<ZipCodeAddress> findByZipCodes(Collection<ZipCode> zipCodes) {
        return zipCodes.stream().map(z -> byCode.get(z.digits())).filter(a -> a != null).toList();
    }

    @Override
    public List<ZipCode> findZipCodesByStreetSource(DataSource source, int limit) {
        return byCode.values().stream().filter(a -> a.streetSource() == source)
                .map(ZipCodeAddress::zipCode).limit(limit).toList();
    }

    @Override
    public void updateStreet(Integer id, String street, String streetDetail, DataSource source) {
        updates++;
        byCode.replaceAll((code, a) -> a.id().equals(id) ? a.withStreet(street, streetDetail, source) : a);
    }
}
