package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.application.zipcode.port.in.FindZipCodeUseCase;
import br.com.all.zip.application.zipcode.port.in.ReconcileZipCodeWithViaCepUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/zip-codes")
public class ZipCodeController {

    private final FindZipCodeUseCase findZipCode;
    private final ReconcileZipCodeWithViaCepUseCase reconcileWithViaCep;

    public ZipCodeController(FindZipCodeUseCase findZipCode, ReconcileZipCodeWithViaCepUseCase reconcileWithViaCep) {
        this.findZipCode = findZipCode;
        this.reconcileWithViaCep = reconcileWithViaCep;
    }

    @GetMapping("/{zipCode}")
    public ZipCodeResponse find(@PathVariable String zipCode) {
        return ZipCodeResponse.from(findZipCode.find(zipCode));
    }

    @PostMapping("/{zipCode}/reconcile")
    public ZipCodeResponse reconcile(@PathVariable String zipCode) {
        return ZipCodeResponse.from(reconcileWithViaCep.reconcile(zipCode));
    }
}
