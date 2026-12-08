package br.com.all.zip.application.zipcode.port.in;

import br.com.all.zip.application.zipcode.ViaCepBatchReport;

public interface ReconcileLegacyStreetsWithViaCepUseCase {
    /** Consulta no ViaCEP até {@code limit} CEPs que ainda têm o logradouro da carga antiga. */
    ViaCepBatchReport reconcile(int limit);
}
