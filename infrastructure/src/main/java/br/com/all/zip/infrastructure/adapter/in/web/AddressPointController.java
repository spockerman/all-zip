package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.application.addresspoint.port.in.FindAddressPointsUseCase;
import br.com.all.zip.application.addresspoint.port.in.SaveAddressPointUseCase;
import br.com.all.zip.domain.addresspoint.AddressPoint;
import br.com.all.zip.domain.addresspoint.NewAddressPoint;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.LocationPrecision;
import br.com.all.zip.domain.zipcode.ZipCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Pontos por imóvel confirmados pelos sistemas consumidores.
 */
@RestController
@RequestMapping("/api/v1/address-points")
public class AddressPointController {

    private final SaveAddressPointUseCase saveAddressPoint;
    private final FindAddressPointsUseCase findAddressPoints;

    public AddressPointController(SaveAddressPointUseCase saveAddressPoint,
                                  FindAddressPointsUseCase findAddressPoints) {
        this.saveAddressPoint = saveAddressPoint;
        this.findAddressPoints = findAddressPoints;
    }

    @PostMapping
    public ResponseEntity<AddressPointResponse> save(@RequestBody AddressPointRequest request) {
        if (request.latitude() == null || request.longitude() == null) {
            throw new IllegalArgumentException("Latitude and longitude are required");
        }
        var saved = saveAddressPoint.save(new NewAddressPoint(ZipCode.of(request.zipCode()), request.number(),
                request.complement(), request.referenceNote(), new GeoPoint(request.latitude(), request.longitude()),
                request.sourceSystem()));
        var location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .queryParam("zipCode", saved.zipCode().digits())
                .queryParam("number", saved.number())
                .build().encode().toUri();
        return ResponseEntity.created(location).body(AddressPointResponse.from(saved));
    }

    @GetMapping
    public List<AddressPointResponse> find(@RequestParam String zipCode,
                                           @RequestParam(required = false) String number) {
        return findAddressPoints.find(zipCode, number).stream().map(AddressPointResponse::from).toList();
    }

    public record AddressPointRequest(String zipCode, String number, String complement, String referenceNote,
                                      BigDecimal latitude, BigDecimal longitude, String sourceSystem) {
    }

    public record AddressPointResponse(Long id, String zipCode, String number, String complement,
                                       String referenceNote, ZipCodeResponse.Location location, String sourceSystem,
                                       Instant createdAt, Instant updatedAt) {
        static AddressPointResponse from(AddressPoint p) {
            return new AddressPointResponse(p.id(), p.zipCode().formatted(), p.number(), p.complement(),
                    p.referenceNote(),
                    p.location() == null ? null : new ZipCodeResponse.Location(p.location().latitude(),
                            p.location().longitude(), LocationPrecision.MANUAL.name(), "MANUAL"),
                    p.sourceSystem(), p.createdAt(), p.updatedAt());
        }
    }
}
