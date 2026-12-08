package br.com.all.zip.application.addressnumber;

import br.com.all.zip.application.addressnumber.port.in.CreateZipCodesFromCnefeUseCase;
import br.com.all.zip.application.addressnumber.port.in.ImportCnefeAddressesUseCase;
import br.com.all.zip.domain.addressnumber.AddressNumberRepository;
import br.com.all.zip.domain.addressnumber.CnefeAddress;
import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.NewZipCode;
import br.com.all.zip.domain.zipcode.StreetNameRepair;
import br.com.all.zip.domain.zipcode.ZipCodeRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Carga dos endereços do CNEFE em lotes (repetir atualiza os mesmos registros) e criação dos CEPs
 * que só existem no CNEFE.
 */
public class AddressNumberApplicationService implements ImportCnefeAddressesUseCase, CreateZipCodesFromCnefeUseCase {

    static final int BATCH_SIZE = 20_000;
    static final int ZIP_CODE_BATCH_SIZE = 1_000;

    private final AddressNumberRepository repository;
    private final ZipCodeRepository zipCodes;
    private final StreetNameRepair streetNames;
    private final int batchSize;

    public AddressNumberApplicationService(AddressNumberRepository repository, ZipCodeRepository zipCodes,
                                           StreetNameRepair streetNames) {
        this(repository, zipCodes, streetNames, BATCH_SIZE);
    }

    AddressNumberApplicationService(AddressNumberRepository repository, ZipCodeRepository zipCodes,
                                    StreetNameRepair streetNames, int batchSize) {
        this.repository = repository;
        this.zipCodes = zipCodes;
        this.streetNames = streetNames;
        this.batchSize = batchSize;
    }

    /**
     * Para cada CEP do CNEFE ausente da base: logradouro mais frequente, cidade mais frequente e
     * centro dos endereços. Sem cidade ligada ou sem logradouro, o CEP não é criado.
     */
    @Override
    public NewZipCodesReport createMissingZipCodes() {
        var missing = repository.findZipCodesMissingFromBase();
        long created = 0;
        long withoutCity = 0;
        long withoutStreet = 0;
        int size = Math.min(batchSize, ZIP_CODE_BATCH_SIZE);
        for (int from = 0; from < missing.size(); from += size) {
            var batch = new ArrayList<NewZipCode>();
            for (var summary : repository.summarize(missing.subList(from, Math.min(from + size, missing.size())))) {
                if (summary.cityId() == null || summary.center() == null) {
                    withoutCity++;
                    continue;
                }
                var street = streetNames.mostFrequent(summary.streets());
                if (street.isEmpty()) {
                    withoutStreet++;
                    continue;
                }
                batch.add(new NewZipCode(summary.zipCode(), street.get(), summary.cityId(), summary.center(),
                        DataSource.CNEFE));
            }
            created += zipCodes.insertNew(batch);
        }
        return new NewZipCodesReport(missing.size(), created, withoutCity, withoutStreet);
    }

    @Override
    public CnefeAddressImportReport importAddresses(Stream<CnefeAddress> addresses) {
        long[] counts = new long[3];
        var batch = new ArrayList<CnefeAddress>(batchSize);
        addresses.forEach(address -> {
            batch.add(address);
            if (batch.size() == batchSize) {
                flush(batch, counts);
            }
        });
        flush(batch, counts);
        return new CnefeAddressImportReport(counts[0], counts[1], counts[2]);
    }

    private void flush(List<CnefeAddress> batch, long[] counts) {
        if (batch.isEmpty()) {
            return;
        }
        counts[0] += repository.upsert(List.copyOf(batch));
        counts[1] += batch.stream().filter(CnefeAddress::atBuilding).count();
        counts[2] += batch.stream().filter(a -> a.number() != null).count();
        batch.clear();
    }
}
