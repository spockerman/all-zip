package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.application.addresspoint.port.in.SaveAddressPointUseCase;
import br.com.all.zip.domain.AddressPoint.AddressPoint;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Date;

/**
 * Gravação de ponto por imóvel. A etapa 2 devolve o id e cria a leitura.
 */
@RestController
@RequestMapping("/api/v1/address-points")
public class AddressPointController {

    private final SaveAddressPointUseCase saveAddressPoint;

    public AddressPointController(SaveAddressPointUseCase saveAddressPoint) {
        this.saveAddressPoint = saveAddressPoint;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void save(@RequestBody AddressPointRequest request) {
        var now = new Date();
        saveAddressPoint.save(AddressPoint.with(null, request.zipCodeId(), request.number(), request.complement(),
                request.referenceNote(), request.zipCode(), request.latitude(), request.longitude(), now, now));
    }

    public record AddressPointRequest(Integer zipCodeId, String zipCode, String number, String complement,
                                      String referenceNote, String latitude, String longitude) {
    }
}
