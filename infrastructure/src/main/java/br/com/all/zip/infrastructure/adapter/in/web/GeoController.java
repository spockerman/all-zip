package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.application.geocoding.port.in.GeocodeUseCase;
import br.com.all.zip.application.geocoding.port.in.ReverseGeocodeUseCase;
import br.com.all.zip.application.zipcode.port.in.FindNearbyZipCodesUseCase;
import br.com.all.zip.domain.addressnumber.GeocodedAddress;
import br.com.all.zip.domain.geo.Located;
import br.com.all.zip.domain.geo.NearbyQuery;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/**
 * Geocodificação por número, reversa e busca por proximidade.
 * Coordenadas por imóvel: IBGE, CNEFE 2022.
 */
@RestController
@RequestMapping("/api/v1")
public class GeoController {

    private final GeocodeUseCase geocode;
    private final ReverseGeocodeUseCase reverseGeocode;
    private final FindNearbyZipCodesUseCase findNearby;

    public GeoController(GeocodeUseCase geocode, ReverseGeocodeUseCase reverseGeocode,
                         FindNearbyZipCodesUseCase findNearby) {
        this.geocode = geocode;
        this.reverseGeocode = reverseGeocode;
        this.findNearby = findNearby;
    }

    @GetMapping("/geocode")
    public GeocodedResponse geocode(@RequestParam String zipCode, @RequestParam(required = false) String number) {
        return GeocodedResponse.from(geocode.geocode(zipCode, number));
    }

    @GetMapping("/reverse")
    public GeocodedResponse reverse(@RequestParam BigDecimal lat, @RequestParam BigDecimal lon) {
        return GeocodedResponse.from(reverseGeocode.reverse(new GeoPoint(lat, lon)));
    }

    @GetMapping("/addresses/nearby")
    public PageResponse<LocatedResponse> nearby(@RequestParam BigDecimal lat, @RequestParam BigDecimal lon,
                                                @RequestParam(defaultValue = "500") int radius,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(findNearby.findNearby(new NearbyQuery(new GeoPoint(lat, lon), radius),
                new PageQuery(page, size)).map(LocatedResponse::from));
    }

    /**
     * @param location       ponto encontrado e a precisão (MANUAL, ADDRESS, INTERPOLATED, STREET, ZIP_CODE);
     *                       {@code address.location} traz o mesmo ponto
     * @param distanceMeters só na reversa: distância até o ponto pedido
     */
    public record GeocodedResponse(String number, ZipCodeResponse.Location location, Long distanceMeters,
                                   ZipCodeResponse address) {
        static GeocodedResponse from(GeocodedAddress g) {
            var precision = g.precision();
            var found = new ZipCodeResponse.Location(g.location().latitude(), g.location().longitude(),
                    precision.name(),
                    switch (precision) {
                        case ADDRESS, INTERPOLATED, STREET -> "CNEFE";
                        case MANUAL -> "MANUAL";
                        case ZIP_CODE -> g.address().locationSource() == null ? null
                                : g.address().locationSource().name();
                    });
            // O endereço devolvido leva o ponto encontrado, não o centro do CEP, para não haver duas coordenadas.
            return new GeocodedResponse(g.number(), found,
                    g.distanceMeters() == null ? null : Math.round(g.distanceMeters()),
                    ZipCodeResponse.from(g.address()).withLocation(found));
        }
    }

    public record LocatedResponse(long distanceMeters, ZipCodeResponse address) {
        static LocatedResponse from(Located<ZipCodeAddress> located) {
            return new LocatedResponse(Math.round(located.distanceMeters()), ZipCodeResponse.from(located.item()));
        }
    }
}
