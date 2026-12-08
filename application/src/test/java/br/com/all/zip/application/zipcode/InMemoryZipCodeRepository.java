package br.com.all.zip.application.zipcode;

import br.com.all.zip.domain.geo.Located;
import br.com.all.zip.domain.geo.NearbyQuery;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;
import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.NewZipCode;
import br.com.all.zip.domain.zipcode.StreetQuery;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import br.com.all.zip.domain.zipcode.ZipCodeRepository;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public class InMemoryZipCodeRepository implements ZipCodeRepository {

    final Map<String, ZipCodeAddress> byCode = new TreeMap<>();
    public final List<NewZipCode> inserted = new java.util.ArrayList<>();
    int updates;

    public boolean contains(ZipCode zipCode) {
        return byCode.containsKey(zipCode.digits())
                || inserted.stream().anyMatch(z -> z.zipCode().equals(zipCode));
    }

    @Override
    public int insertNew(List<NewZipCode> zipCodes) {
        int created = 0;
        for (var zipCode : zipCodes) {
            if (!contains(zipCode.zipCode())) {
                inserted.add(zipCode);
                created++;
            }
        }
        return created;
    }

    public InMemoryZipCodeRepository add(ZipCodeAddress address) {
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

    @Override
    public PageResult<ZipCodeAddress> searchStreets(StreetQuery query, PageQuery page) {
        var matches = byCode.values().stream()
                .filter(a -> query.cityId() == null || query.cityId().equals(a.city().id()))
                .filter(a -> query.terms().stream().allMatch(t -> StreetQuery.normalize(a.street()).contains(t)))
                .sorted(Comparator.comparing(ZipCodeAddress::street))
                .toList();
        return page(matches, page);
    }

    @Override
    public Optional<Located<ZipCodeAddress>> findNearest(GeoPoint point, int maxDistanceMeters) {
        return located(point).filter(l -> l.distanceMeters() <= maxDistanceMeters).findFirst();
    }

    @Override
    public PageResult<Located<ZipCodeAddress>> findNearby(NearbyQuery query, PageQuery page) {
        return page(located(query.center()).filter(l -> l.distanceMeters() <= query.radiusMeters()).toList(), page);
    }

    private java.util.stream.Stream<Located<ZipCodeAddress>> located(GeoPoint point) {
        return byCode.values().stream()
                .filter(a -> a.location() != null)
                .map(a -> new Located<>(a, a.location().distanceMeters(point)))
                .sorted(Comparator.comparingDouble(Located::distanceMeters));
    }

    private static <T> PageResult<T> page(List<T> all, PageQuery page) {
        var items = all.stream().skip(page.offset()).limit(page.size()).toList();
        return new PageResult<>(items, page.page(), page.size(), all.size());
    }
}
