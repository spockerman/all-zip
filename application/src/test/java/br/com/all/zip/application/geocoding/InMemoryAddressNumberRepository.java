package br.com.all.zip.application.geocoding;

import br.com.all.zip.domain.addressnumber.AddressNumberRepository;
import br.com.all.zip.domain.addressnumber.CnefeAddress;
import br.com.all.zip.domain.addressnumber.CnefeZipCodeSummary;
import br.com.all.zip.domain.addressnumber.NumberedAddress;
import br.com.all.zip.domain.addressnumber.NumberedPoint;
import br.com.all.zip.domain.geo.Located;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryAddressNumberRepository implements AddressNumberRepository {

    public final Map<Long, CnefeAddress> byId = new LinkedHashMap<>();
    public final List<Integer> batchSizes = new ArrayList<>();
    private final Map<String, Integer> cityByMunicipality = new HashMap<>();
    private Predicate<ZipCode> inBase = zipCode -> false;

    public InMemoryAddressNumberRepository city(String municipalityCode, int cityId) {
        cityByMunicipality.put(municipalityCode, cityId);
        return this;
    }

    public InMemoryAddressNumberRepository base(Predicate<ZipCode> inBase) {
        this.inBase = inBase;
        return this;
    }

    @Override
    public List<ZipCode> findZipCodesMissingFromBase() {
        return byId.values().stream().map(CnefeAddress::zipCode).distinct()
                .filter(z -> !inBase.test(z)).sorted(Comparator.comparing(ZipCode::digits)).toList();
    }

    @Override
    public List<CnefeZipCodeSummary> summarize(Collection<ZipCode> zipCodes) {
        return zipCodes.stream().map(zipCode -> {
            var addresses = byId.values().stream().filter(a -> a.zipCode().equals(zipCode)).toList();
            var city = addresses.stream().map(a -> cityByMunicipality.get(a.municipalityCode()))
                    .filter(Objects::nonNull)
                    .collect(Collectors.groupingBy(c -> c, Collectors.counting()))
                    .entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
            var streets = addresses.stream().filter(a -> !a.streetFull().isBlank())
                    .collect(Collectors.toMap(CnefeAddress::streetFull, a -> 1, Integer::sum));
            return new CnefeZipCodeSummary(zipCode, city, streets,
                    center(addresses.stream().map(CnefeAddress::location).toList()).orElse(null));
        }).toList();
    }

    @Override
    public int upsert(List<CnefeAddress> batch) {
        batchSizes.add(batch.size());
        batch.forEach(a -> byId.put(a.cnefeId(), a));
        return batch.size();
    }

    @Override
    public Optional<GeoPoint> findBuilding(ZipCode zipCode, int number) {
        return center(byId.values().stream()
                .filter(a -> a.zipCode().equals(zipCode) && Integer.valueOf(number).equals(a.number()) && a.atBuilding())
                .map(CnefeAddress::location).toList());
    }

    @Override
    public Neighbors findNeighbors(ZipCode zipCode, int number) {
        var sameSide = byId.values().stream()
                .filter(a -> a.zipCode().equals(zipCode) && a.atBuilding() && a.number() != null
                        && a.number() % 2 == number % 2)
                .map(a -> new NumberedPoint(a.number(), a.location()))
                .toList();
        return new Neighbors(
                sameSide.stream().filter(p -> p.number() < number).max(Comparator.comparingInt(NumberedPoint::number)),
                sameSide.stream().filter(p -> p.number() > number).min(Comparator.comparingInt(NumberedPoint::number)));
    }

    @Override
    public Optional<GeoPoint> findZipCodeCenter(ZipCode zipCode) {
        return center(byId.values().stream().filter(a -> a.zipCode().equals(zipCode) && a.geoLevel() <= 4)
                .map(CnefeAddress::location).toList());
    }

    @Override
    public Optional<Located<NumberedAddress>> findNearest(GeoPoint point, int maxDistanceMeters) {
        return byId.values().stream()
                .filter(a -> a.number() != null)
                .map(a -> new Located<>(new NumberedAddress(a.zipCode(), a.number(), a.numberModifier(), a.location(),
                        a.geoLevel()), a.location().distanceMeters(point)))
                .filter(l -> l.distanceMeters() <= maxDistanceMeters)
                .min(Comparator.comparingDouble(Located::distanceMeters));
    }

    private static Optional<GeoPoint> center(List<GeoPoint> points) {
        if (points.isEmpty()) {
            return Optional.empty();
        }
        var n = BigDecimal.valueOf(points.size());
        var lat = points.stream().map(GeoPoint::latitude).reduce(BigDecimal.ZERO, BigDecimal::add);
        var lon = points.stream().map(GeoPoint::longitude).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Optional.of(new GeoPoint(lat.divide(n, 7, RoundingMode.HALF_UP), lon.divide(n, 7, RoundingMode.HALF_UP)));
    }
}
