package br.com.all.zip.application.zipcode.port.in;

import br.com.all.zip.application.zipcode.CnefeStreetRecord;
import br.com.all.zip.application.zipcode.StreetRepairReport;

import java.util.stream.Stream;

public interface RepairStreetsFromCnefeUseCase {
    /** Corrige os logradouros da carga antiga com os nomes do CNEFE dos mesmos CEPs. */
    StreetRepairReport repair(Stream<CnefeStreetRecord> records);
}
