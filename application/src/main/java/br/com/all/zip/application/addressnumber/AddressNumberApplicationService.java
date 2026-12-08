package br.com.all.zip.application.addressnumber;

import br.com.all.zip.application.addressnumber.port.in.ImportCnefeAddressesUseCase;
import br.com.all.zip.domain.addressnumber.AddressNumberRepository;
import br.com.all.zip.domain.addressnumber.CnefeAddress;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Carga dos endereços do CNEFE em lotes. Repetir a carga atualiza os mesmos registros.
 */
public class AddressNumberApplicationService implements ImportCnefeAddressesUseCase {

    static final int BATCH_SIZE = 20_000;

    private final AddressNumberRepository repository;
    private final int batchSize;

    public AddressNumberApplicationService(AddressNumberRepository repository) {
        this(repository, BATCH_SIZE);
    }

    AddressNumberApplicationService(AddressNumberRepository repository, int batchSize) {
        this.repository = repository;
        this.batchSize = batchSize;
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
