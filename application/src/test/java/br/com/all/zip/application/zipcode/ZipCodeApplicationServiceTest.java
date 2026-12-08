package br.com.all.zip.application.zipcode;

import br.com.all.zip.domain.viaCep.ViaCepAddress;
import br.com.all.zip.domain.viaCep.ViaCepLookupPort;
import br.com.all.zip.domain.viaCep.ViaCepUnavailableException;
import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.InvalidZipCodeException;
import br.com.all.zip.domain.zipcode.StreetNameRepair;
import br.com.all.zip.domain.zipcode.StreetReconciliationPolicy;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import br.com.all.zip.domain.zipcode.ZipCodeNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ZipCodeApplicationServiceTest {

    private static final ZipCodeAddress.CityRef OSASCO = new ZipCodeAddress.CityRef(9924, "3534401", "Osasco");

    private final InMemoryZipCodeRepository repository = new InMemoryZipCodeRepository()
            .add(address(1, "06010010", "Rua Felipe Ant", DataSource.LEGACY_SEED))
            .add(address(2, "06010020", "Rua Duque de Caxias", DataSource.LEGACY_SEED))
            .add(address(3, "06010030", "Pra", DataSource.LEGACY_SEED))
            .add(address(4, "06010040", "Avenida Já Corrigida", DataSource.MANUAL));

    private final Map<String, Object> viaCepAnswers = new HashMap<>();
    private final AtomicInteger pauses = new AtomicInteger();

    private final ViaCepLookupPort viaCep = zipCode -> {
        var answer = viaCepAnswers.get(zipCode.digits());
        if (answer instanceof RuntimeException e) {
            throw e;
        }
        return Optional.ofNullable((String) answer).map(ZipCodeApplicationServiceTest::viaCepAddress);
    };

    private final ZipCodeApplicationService service = new ZipCodeApplicationService(repository, viaCep,
            new StreetReconciliationPolicy(), new StreetNameRepair(), pauses::incrementAndGet);

    @Test
    void findsByZipCodeWithOrWithoutHyphen() {
        assertThat(service.find("06010-010").id()).isEqualTo(1);
        assertThat(service.find("06010010").id()).isEqualTo(1);
    }

    @Test
    void unknownAndInvalidZipCodes() {
        assertThatThrownBy(() -> service.find("00000-000")).isInstanceOf(ZipCodeNotFoundException.class);
        assertThatThrownBy(() -> service.find("123")).isInstanceOf(InvalidZipCodeException.class);
    }

    @Test
    void findDoesNotWrite() {
        service.find("06010-010");
        assertThat(repository.updates).isZero();
    }

    @Test
    void reconcileReplacesDivergentStreetWithViaCep() {
        viaCepAnswers.put("06010010", "Rua Felipe Antônio");

        var result = service.reconcile("06010-010");

        assertThat(result.street()).isEqualTo("Rua Felipe Antônio");
        assertThat(result.streetSource()).isEqualTo(DataSource.VIACEP);
        assertThat(repository.byCode.get("06010010").street()).isEqualTo("Rua Felipe Antônio");
    }

    @Test
    void reconcileConfirmsEqualLegacyStreet() {
        viaCepAnswers.put("06010020", "Rua Duque de Caxias");

        var result = service.reconcile("06010-020");

        assertThat(result.street()).isEqualTo("Rua Duque de Caxias");
        assertThat(result.streetSource()).isEqualTo(DataSource.VIACEP);
    }

    @Test
    void reconcileKeepsAddressWhenViaCepDoesNotKnowIt() {
        assertThat(service.reconcile("06010-010").streetSource()).isEqualTo(DataSource.LEGACY_SEED);
        assertThat(repository.updates).isZero();
    }

    @Test
    void reconcileKeepsNonLegacyStreetWhenViaCepAgrees() {
        viaCepAnswers.put("06010040", "Avenida Ja Corrigida");
        assertThat(service.reconcile("06010-040").streetSource()).isEqualTo(DataSource.MANUAL);
        assertThat(repository.updates).isZero();
    }

    @Test
    void batchReconcilesLegacyStreetsWithPauseBetweenCalls() {
        viaCepAnswers.put("06010010", "Rua Felipe Antônio");
        viaCepAnswers.put("06010020", "Rua Duque de Caxias");
        viaCepAnswers.put("06010030", new ViaCepUnavailableException("timeout", null));

        var report = service.reconcile(10);

        assertThat(report).isEqualTo(new ViaCepBatchReport(3, 1, 1, 0, 1));
        assertThat(pauses.get()).isEqualTo(2);
    }

    @Test
    void batchCountsUnknownZipCodesAndHonorsLimit() {
        var report = service.reconcile(2);
        assertThat(report).isEqualTo(new ViaCepBatchReport(2, 0, 0, 2, 0));
    }

    @Test
    void repairsStreetsFromCnefe() {
        var records = Stream.of(
                new CnefeStreetRecord("06010-010", "RUA FELIPE ANTÔNIO"),
                new CnefeStreetRecord("06010010", "RUA FELIPE ANTÔNIO"),
                new CnefeStreetRecord("06010020", "RUA DUQUE DE CAXIAS"),
                new CnefeStreetRecord("06010030", "AVENIDA DOS AUTONOMISTAS"),
                new CnefeStreetRecord("06010040", "AVENIDA JÁ CORRIGIDA"),
                new CnefeStreetRecord("99999999", "RUA FORA DA BASE"),
                new CnefeStreetRecord("", "SEM CEP"),
                new CnefeStreetRecord("06010010", " "));

        var report = service.repair(records);

        assertThat(report).isEqualTo(new StreetRepairReport(5, 1, 1, 1, 1, 1));
        assertThat(repository.byCode.get("06010010").street()).isEqualTo("Rua Felipe Antônio");
        assertThat(repository.byCode.get("06010010").streetSource()).isEqualTo(DataSource.CNEFE);
        assertThat(repository.byCode.get("06010020").streetSource()).isEqualTo(DataSource.CNEFE);
        assertThat(repository.byCode.get("06010030").streetSource()).isEqualTo(DataSource.LEGACY_SEED);
    }

    @Test
    void repairIsIdempotent() {
        var first = service.repair(Stream.of(new CnefeStreetRecord("06010010", "RUA FELIPE ANTÔNIO")));
        var second = service.repair(Stream.of(new CnefeStreetRecord("06010010", "RUA FELIPE ANTÔNIO")));
        assertThat(first.fixed()).isEqualTo(1);
        assertThat(second.alreadyFixed()).isEqualTo(1);
        assertThat(second.fixed()).isZero();
    }

    @Test
    void repairWorksInBatches() {
        var many = new InMemoryZipCodeRepository();
        var records = Stream.<CnefeStreetRecord>builder();
        for (int i = 0; i < ZipCodeApplicationService.BATCH_SIZE + 5; i++) {
            var code = String.format("%08d", 10_000_000 + i);
            many.add(address(i + 1, code, "Rua Jos", DataSource.LEGACY_SEED));
            records.add(new CnefeStreetRecord(code, "RUA JOSÉ"));
        }
        var batchService = new ZipCodeApplicationService(many, viaCep, new StreetReconciliationPolicy(),
                new StreetNameRepair(), () -> { });

        assertThat(batchService.repair(records.build()).fixed()).isEqualTo(ZipCodeApplicationService.BATCH_SIZE + 5);
    }

    private static ZipCodeAddress address(int id, String code, String street, DataSource source) {
        return new ZipCodeAddress(id, new ZipCode(code), street, null, source, null, OSASCO, null, null, null, 11);
    }

    private static ViaCepAddress viaCepAddress(String street) {
        return new ViaCepAddress("", street, "", "Centro", "Osasco", "SP", "São Paulo", "Sudeste",
                "3534401", "", "11", "");
    }
}
