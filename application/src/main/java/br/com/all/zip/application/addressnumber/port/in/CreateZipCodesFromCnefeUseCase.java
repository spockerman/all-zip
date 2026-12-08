package br.com.all.zip.application.addressnumber.port.in;

import br.com.all.zip.application.addressnumber.NewZipCodesReport;

public interface CreateZipCodesFromCnefeUseCase {
    /** Cria na base os CEPs que só existem nos endereços do CNEFE já carregados. Repetir não duplica. */
    NewZipCodesReport createMissingZipCodes();
}
