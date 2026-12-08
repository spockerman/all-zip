package br.com.all.zip.application.geocoding;

import br.com.all.zip.application.geocoding.port.in.GeocodeUseCase;
import br.com.all.zip.application.geocoding.port.in.ReverseGeocodeUseCase;
import br.com.all.zip.domain.addressnumber.AddressNumberRepository;
import br.com.all.zip.domain.addressnumber.GeocodedAddress;
import br.com.all.zip.domain.addressnumber.LocationNotFoundException;
import br.com.all.zip.domain.addressnumber.NumberInterpolation;
import br.com.all.zip.domain.addresspoint.AddressPoint;
import br.com.all.zip.domain.addresspoint.AddressPointRepository;
import br.com.all.zip.domain.geo.NearbyQuery;
import br.com.all.zip.domain.geo.NothingNearbyException;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.LocationPrecision;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import br.com.all.zip.domain.zipcode.ZipCodeNotFoundException;
import br.com.all.zip.domain.zipcode.ZipCodeRepository;

import java.util.Comparator;
import java.util.Optional;

/**
 * Geocodificação por número e reversa. Ordem de preferência: ponto confirmado por um sistema
 * (MANUAL), ponto do imóvel no CNEFE (ADDRESS), interpolação entre vizinhos do mesmo lado
 * (INTERPOLATED), centro dos endereços do CEP (STREET) e coordenada do CEP (ZIP_CODE).
 */
public class GeocodingApplicationService implements GeocodeUseCase, ReverseGeocodeUseCase {

    /** A reversa não devolve nada mais longe que isto do ponto pedido. */
    public static final int REVERSE_MAX_DISTANCE_METERS = NearbyQuery.MAX_RADIUS_METERS;

    /** Até esta distância, a reversa prefere o imóvel do CNEFE ao ponto do CEP. */
    public static final int ADDRESS_MATCH_METERS = 150;

    private final ZipCodeRepository zipCodes;
    private final AddressNumberRepository addressNumbers;
    private final AddressPointRepository addressPoints;

    public GeocodingApplicationService(ZipCodeRepository zipCodes, AddressNumberRepository addressNumbers,
                                       AddressPointRepository addressPoints) {
        this.zipCodes = zipCodes;
        this.addressNumbers = addressNumbers;
        this.addressPoints = addressPoints;
    }

    @Override
    public GeocodedAddress geocode(String rawZipCode, String rawNumber) {
        var zipCode = ZipCode.of(rawZipCode);
        var address = zipCodes.findByZipCode(zipCode).orElseThrow(() -> new ZipCodeNotFoundException(zipCode));
        var number = rawNumber == null || rawNumber.isBlank() ? null : rawNumber.strip();
        return byNumber(address, number)
                .or(() -> addressNumbers.findZipCodeCenter(zipCode)
                        .map(p -> result(address, number, p, LocationPrecision.STREET)))
                .or(() -> Optional.ofNullable(address.location())
                        .map(p -> result(address, number, p, LocationPrecision.ZIP_CODE)))
                .orElseThrow(() -> new LocationNotFoundException(zipCode));
    }

    private Optional<GeocodedAddress> byNumber(ZipCodeAddress address, String number) {
        if (number == null) {
            return Optional.empty();
        }
        var zipCode = address.zipCode();
        var manual = addressPoints.findByZipCode(zipCode, number).stream()
                .filter(p -> p.location() != null)
                .min(Comparator.comparing((AddressPoint p) -> p.complement() != null).thenComparing(AddressPoint::id));
        if (manual.isPresent()) {
            return Optional.of(result(address, number, manual.get().location(), LocationPrecision.MANUAL));
        }
        var numeric = NumberInterpolation.parseNumber(number);
        if (numeric == null) {
            return Optional.empty();
        }
        var building = addressNumbers.findBuilding(zipCode, numeric);
        if (building.isPresent()) {
            return Optional.of(result(address, number, building.get(), LocationPrecision.ADDRESS));
        }
        var neighbors = addressNumbers.findNeighbors(zipCode, numeric);
        if (neighbors.lower().isPresent() && neighbors.upper().isPresent()) {
            var point = NumberInterpolation.between(neighbors.lower().get(), neighbors.upper().get(), numeric);
            return Optional.of(result(address, number, point, LocationPrecision.INTERPOLATED));
        }
        return Optional.empty();
    }

    @Override
    public GeocodedAddress reverse(GeoPoint point) {
        var building = addressNumbers.findNearest(point, REVERSE_MAX_DISTANCE_METERS);
        if (building.isPresent() && building.get().distanceMeters() <= ADDRESS_MATCH_METERS) {
            var found = building.get();
            var address = zipCodes.findByZipCode(found.item().zipCode());
            if (address.isPresent()) {
                return new GeocodedAddress(address.get(), numberText(found.item().number()), found.item().location(),
                        LocationPrecision.ADDRESS, found.distanceMeters());
            }
        }
        var nearestZipCode = zipCodes.findNearest(point, REVERSE_MAX_DISTANCE_METERS);
        if (nearestZipCode.isPresent()) {
            var found = nearestZipCode.get();
            return new GeocodedAddress(found.item(), null, found.item().location(), LocationPrecision.ZIP_CODE,
                    found.distanceMeters());
        }
        return building.flatMap(found -> zipCodes.findByZipCode(found.item().zipCode())
                        .map(address -> new GeocodedAddress(address, numberText(found.item().number()),
                                found.item().location(), LocationPrecision.ADDRESS, found.distanceMeters())))
                .orElseThrow(() -> new NothingNearbyException(point, REVERSE_MAX_DISTANCE_METERS));
    }

    private static String numberText(Integer number) {
        return number == null ? null : number.toString();
    }

    private static GeocodedAddress result(ZipCodeAddress address, String number, GeoPoint point,
                                          LocationPrecision precision) {
        return new GeocodedAddress(address, number, point, precision, null);
    }
}
