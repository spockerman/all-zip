package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.application.zipcode.port.in.FindNearbyZipCodesUseCase;
import br.com.all.zip.application.zipcode.port.in.ReverseGeocodeUseCase;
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
 * Geocodificação reversa e busca por proximidade. Até a etapa 3 usam a coordenada do CEP.
 */
@RestController
@RequestMapping("/api/v1")
public class GeoController {

    private final ReverseGeocodeUseCase reverseGeocode;
    private final FindNearbyZipCodesUseCase findNearby;

    public GeoController(ReverseGeocodeUseCase reverseGeocode, FindNearbyZipCodesUseCase findNearby) {
        this.reverseGeocode = reverseGeocode;
        this.findNearby = findNearby;
    }

    @GetMapping("/reverse")
    public LocatedResponse reverse(@RequestParam BigDecimal lat, @RequestParam BigDecimal lon) {
        return LocatedResponse.from(reverseGeocode.reverse(new GeoPoint(lat, lon)));
    }

    @GetMapping("/addresses/nearby")
    public PageResponse<LocatedResponse> nearby(@RequestParam BigDecimal lat, @RequestParam BigDecimal lon,
                                                @RequestParam(defaultValue = "500") int radius,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(findNearby.findNearby(new NearbyQuery(new GeoPoint(lat, lon), radius),
                new PageQuery(page, size)).map(LocatedResponse::from));
    }

    public record LocatedResponse(long distanceMeters, ZipCodeResponse address) {
        static LocatedResponse from(Located<ZipCodeAddress> located) {
            return new LocatedResponse(Math.round(located.distanceMeters()), ZipCodeResponse.from(located.item()));
        }
    }
}
