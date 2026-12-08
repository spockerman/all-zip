package br.com.all.zip.application.zipcode.port.in;

import br.com.all.zip.domain.zipcode.ZipCodeAddress;

public interface ReconcileZipCodeWithViaCepUseCase {
    /** Compara o logradouro com o do ViaCEP e grava o do ViaCEP quando diverge. */
    ZipCodeAddress reconcile(String rawZipCode);
}
