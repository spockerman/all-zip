package br.com.all.zip.infrastructure.adapter.in.cli;

import br.com.all.zip.application.addressnumber.CnefeAddressImportReport;
import br.com.all.zip.application.addressnumber.NewZipCodesReport;
import br.com.all.zip.application.addressnumber.port.in.CreateZipCodesFromCnefeUseCase;
import br.com.all.zip.application.addressnumber.port.in.ImportCnefeAddressesUseCase;
import br.com.all.zip.application.city.MunicipalityImportReport;
import br.com.all.zip.application.city.port.in.ImportMunicipalityCodesUseCase;
import br.com.all.zip.application.zipcode.CnefeStreetRecord;
import br.com.all.zip.application.zipcode.StreetRepairReport;
import br.com.all.zip.application.zipcode.ViaCepBatchReport;
import br.com.all.zip.application.zipcode.port.in.ReconcileLegacyStreetsWithViaCepUseCase;
import br.com.all.zip.application.zipcode.port.in.RepairStreetsFromCnefeUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.support.GenericApplicationContext;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ImportRunnerTest {

    @TempDir
    Path dir;

    private final List<String> calls = new ArrayList<>();
    private final List<CnefeStreetRecord> repaired = new ArrayList<>();
    private final AtomicInteger exits = new AtomicInteger();

    private final ImportMunicipalityCodesUseCase importCodes = () -> {
        calls.add("ibge");
        return new MunicipalityImportReport(2, 1, List.of("Barueri/SP"));
    };
    private final RepairStreetsFromCnefeUseCase repair = records -> {
        calls.add("cnefe");
        records.forEach(repaired::add);
        return new StreetRepairReport(1, 0, 0, 0, 1, 0);
    };
    private final ReconcileLegacyStreetsWithViaCepUseCase viaCep = limit -> {
        calls.add("viacep:" + limit);
        return new ViaCepBatchReport(limit, 1, 0, 0, 0);
    };

    private final List<Long> importedAddresses = new ArrayList<>();
    private final ImportCnefeAddressesUseCase importAddresses = addresses -> {
        calls.add("addresses");
        addresses.forEach(a -> importedAddresses.add(a.cnefeId()));
        return new CnefeAddressImportReport(importedAddresses.size(), 1, 1);
    };

    private final CreateZipCodesFromCnefeUseCase createZipCodes = () -> {
        calls.add("zip-codes");
        return new NewZipCodesReport(2, 1, 1, 0);
    };

    private void run(ImportProperties properties) {
        var context = new GenericApplicationContext();
        context.refresh();
        new ImportRunner(properties, importCodes, repair, viaCep, importAddresses, createZipCodes, context,
                exits::incrementAndGet)
                .run(new DefaultApplicationArguments());
        context.close();
    }

    @Test
    void doesNothingWhenNoImportIsRequested() {
        run(new ImportProperties(false, null, null, null, 0, null));

        assertThat(calls).isEmpty();
        assertThat(exits).hasValue(0);
    }

    @Test
    void runsEveryImportInOrderAndExits() throws IOException {
        var file = Files.writeString(dir.resolve("SP.csv"), """
                COD_UNICO_ENDERECO;CEP;NOM_SEGLOGR;NUM_ENDERECO;LATITUDE;LONGITUDE;NV_GEO_COORD
                7;06010030;RUA X;12;-23.5;-46.7;1
                """);

        run(new ImportProperties(true, List.of(file), null, StandardCharsets.UTF_8, 5, null));

        assertThat(calls).containsExactly("ibge", "cnefe", "addresses", "zip-codes", "viacep:5");
        assertThat(importedAddresses).containsExactly(7L);
        assertThat(repaired).containsExactly(new CnefeStreetRecord("06010030", "RUA X"));
        assertThat(exits).hasValue(1);
    }

    @Test
    void runsOnlyWhatWasRequested() {
        run(new ImportProperties(false, List.of(), null, null, 3, null));

        assertThat(calls).containsExactly("viacep:3");
        assertThat(exits).hasValue(1);
    }

    @Test
    void cnefeAddressesCanBeSkipped() throws IOException {
        var file = Files.writeString(dir.resolve("RJ.csv"), "CEP;NOM_SEGLOGR\n20040002;RUA Y\n");

        run(new ImportProperties(false, List.of(file), false, null, 0, null));

        assertThat(calls).containsExactly("cnefe");
    }

    @Test
    void zipCodesFromCnefeCanRunAloneOrBeTurnedOff() throws IOException {
        run(new ImportProperties(false, List.of(), null, null, 0, true));
        assertThat(calls).containsExactly("zip-codes");
        assertThat(exits).hasValue(1);

        calls.clear();
        var file = Files.writeString(dir.resolve("MG.csv"), """
                COD_UNICO_ENDERECO;CEP;NOM_SEGLOGR;NUM_ENDERECO;LATITUDE;LONGITUDE;NV_GEO_COORD
                8;30140010;RUA Z;5;-19.9;-43.9;1
                """);
        run(new ImportProperties(false, List.of(file), null, null, 0, false));
        assertThat(calls).containsExactly("cnefe", "addresses");
    }
}
