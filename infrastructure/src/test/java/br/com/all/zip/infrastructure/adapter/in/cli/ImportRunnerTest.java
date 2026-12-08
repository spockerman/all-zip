package br.com.all.zip.infrastructure.adapter.in.cli;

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

    private void run(ImportProperties properties) {
        var context = new GenericApplicationContext();
        context.refresh();
        new ImportRunner(properties, importCodes, repair, viaCep, context, exits::incrementAndGet)
                .run(new DefaultApplicationArguments());
        context.close();
    }

    @Test
    void doesNothingWhenNoImportIsRequested() {
        run(new ImportProperties(false, null, null, 0));

        assertThat(calls).isEmpty();
        assertThat(exits).hasValue(0);
    }

    @Test
    void runsEveryImportInOrderAndExits() throws IOException {
        var file = Files.writeString(dir.resolve("SP.csv"), "CEP;NOM_SEGLOGR\n06010030;RUA X\n");

        run(new ImportProperties(true, List.of(file), StandardCharsets.UTF_8, 5));

        assertThat(calls).containsExactly("ibge", "cnefe", "viacep:5");
        assertThat(repaired).containsExactly(new CnefeStreetRecord("06010030", "RUA X"));
        assertThat(exits).hasValue(1);
    }

    @Test
    void runsOnlyWhatWasRequested() {
        run(new ImportProperties(false, List.of(), null, 3));

        assertThat(calls).containsExactly("viacep:3");
        assertThat(exits).hasValue(1);
    }
}
