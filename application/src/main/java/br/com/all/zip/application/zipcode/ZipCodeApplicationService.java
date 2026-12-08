package br.com.all.zip.application.zipcode;

import br.com.all.zip.application.zipcode.port.in.FindNearbyZipCodesUseCase;
import br.com.all.zip.application.zipcode.port.in.FindZipCodeUseCase;
import br.com.all.zip.application.zipcode.port.in.ReconcileLegacyStreetsWithViaCepUseCase;
import br.com.all.zip.application.zipcode.port.in.ReconcileZipCodeWithViaCepUseCase;
import br.com.all.zip.application.zipcode.port.in.RepairStreetsFromCnefeUseCase;
import br.com.all.zip.application.zipcode.port.in.ReverseGeocodeUseCase;
import br.com.all.zip.application.zipcode.port.in.SearchStreetsUseCase;
import br.com.all.zip.domain.geo.Located;
import br.com.all.zip.domain.geo.NearbyQuery;
import br.com.all.zip.domain.geo.NothingNearbyException;
import br.com.all.zip.domain.page.PageQuery;
import br.com.all.zip.domain.page.PageResult;
import br.com.all.zip.domain.viaCep.ViaCepAddress;
import br.com.all.zip.domain.viaCep.ViaCepLookupPort;
import br.com.all.zip.domain.viaCep.ViaCepUnavailableException;
import br.com.all.zip.domain.zipcode.DataSource;
import br.com.all.zip.domain.zipcode.GeoPoint;
import br.com.all.zip.domain.zipcode.InvalidZipCodeException;
import br.com.all.zip.domain.zipcode.StreetNameRepair;
import br.com.all.zip.domain.zipcode.StreetQuery;
import br.com.all.zip.domain.zipcode.StreetReconciliationPolicy;
import br.com.all.zip.domain.zipcode.ZipCode;
import br.com.all.zip.domain.zipcode.ZipCodeAddress;
import br.com.all.zip.domain.zipcode.ZipCodeNotFoundException;
import br.com.all.zip.domain.zipcode.ZipCodeRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ZipCodeApplicationService implements FindZipCodeUseCase, ReconcileZipCodeWithViaCepUseCase,
        RepairStreetsFromCnefeUseCase, ReconcileLegacyStreetsWithViaCepUseCase, SearchStreetsUseCase,
        ReverseGeocodeUseCase, FindNearbyZipCodesUseCase {

    static final int BATCH_SIZE = 1_000;

    /** A reversa não devolve CEP mais longe que isto do ponto pedido. */
    public static final int REVERSE_MAX_DISTANCE_METERS = NearbyQuery.MAX_RADIUS_METERS;

    private final ZipCodeRepository repository;
    private final ViaCepLookupPort viaCep;
    private final StreetReconciliationPolicy reconciliationPolicy;
    private final StreetNameRepair streetNameRepair;
    private final Pause pause;

    public ZipCodeApplicationService(ZipCodeRepository repository, ViaCepLookupPort viaCep,
                                     StreetReconciliationPolicy reconciliationPolicy,
                                     StreetNameRepair streetNameRepair, Pause pause) {
        this.repository = repository;
        this.viaCep = viaCep;
        this.reconciliationPolicy = reconciliationPolicy;
        this.streetNameRepair = streetNameRepair;
        this.pause = pause;
    }

    @Override
    public ZipCodeAddress find(String rawZipCode) {
        var zipCode = ZipCode.of(rawZipCode);
        return repository.findByZipCode(zipCode).orElseThrow(() -> new ZipCodeNotFoundException(zipCode));
    }

    @Override
    public PageResult<ZipCodeAddress> searchStreets(String text, Integer cityId, PageQuery page) {
        return repository.searchStreets(StreetQuery.of(text, cityId), page);
    }

    @Override
    public Located<ZipCodeAddress> reverse(GeoPoint point) {
        return repository.findNearest(point, REVERSE_MAX_DISTANCE_METERS)
                .orElseThrow(() -> new NothingNearbyException(point, REVERSE_MAX_DISTANCE_METERS));
    }

    @Override
    public PageResult<Located<ZipCodeAddress>> findNearby(NearbyQuery query, PageQuery page) {
        return repository.findNearby(query, page);
    }

    @Override
    public ZipCodeAddress reconcile(String rawZipCode) {
        var current = find(rawZipCode);
        return viaCep.findByZipCode(current.zipCode())
                .map(external -> applyViaCep(current, external).address())
                .orElse(current);
    }

    @Override
    public ViaCepBatchReport reconcile(int limit) {
        int updated = 0;
        int confirmed = 0;
        int unknown = 0;
        int failed = 0;
        var zipCodes = repository.findZipCodesByStreetSource(DataSource.LEGACY_SEED, limit);
        for (int i = 0; i < zipCodes.size(); i++) {
            if (i > 0) {
                pause.await();
            }
            var zipCode = zipCodes.get(i);
            try {
                var current = repository.findByZipCode(zipCode);
                var external = current.isPresent() ? viaCep.findByZipCode(zipCode) : Optional.<ViaCepAddress>empty();
                if (current.isEmpty() || external.isEmpty()) {
                    unknown++;
                    continue;
                }
                if (applyViaCep(current.get(), external.get()).changed()) {
                    updated++;
                } else {
                    confirmed++;
                }
            } catch (ViaCepUnavailableException e) {
                failed++;
            }
        }
        return new ViaCepBatchReport(zipCodes.size(), updated, confirmed, unknown, failed);
    }

    private Applied applyViaCep(ZipCodeAddress current, ViaCepAddress external) {
        var decision = reconciliationPolicy.decide(current.street(), external.getLogradouro());
        if (decision.shouldUpdate()) {
            var updated = current.withStreet(external.getLogradouro().strip(), current.streetDetail(), DataSource.VIACEP);
            repository.updateStreet(current.id(), updated.street(), updated.streetDetail(), DataSource.VIACEP);
            return new Applied(updated, true);
        }
        if (current.streetSource() == DataSource.LEGACY_SEED && external.getLogradouro() != null
                && !external.getLogradouro().isBlank()) {
            var confirmed = current.withStreet(current.street(), current.streetDetail(), DataSource.VIACEP);
            repository.updateStreet(current.id(), confirmed.street(), confirmed.streetDetail(), DataSource.VIACEP);
            return new Applied(confirmed, false);
        }
        return new Applied(current, false);
    }

    private record Applied(ZipCodeAddress address, boolean changed) {
    }

    @Override
    public StreetRepairReport repair(Stream<CnefeStreetRecord> records) {
        Map<String, Map<String, Integer>> candidatesByZipCode = new HashMap<>();
        records.forEach(record -> toZipCode(record.zipCode()).ifPresent(zipCode -> {
            if (record.street() != null && !record.street().isBlank()) {
                candidatesByZipCode.computeIfAbsent(zipCode.digits(), k -> new HashMap<>())
                        .merge(record.street().strip().replaceAll("\\s+", " "), 1, Integer::sum);
            }
        }));

        long notInBase = 0;
        long alreadyFixed = 0;
        long confirmed = 0;
        long fixed = 0;
        long noMatch = 0;

        var keys = new ArrayList<>(candidatesByZipCode.keySet());
        keys.sort(null);
        for (int from = 0; from < keys.size(); from += BATCH_SIZE) {
            List<ZipCode> batch = keys.subList(from, Math.min(from + BATCH_SIZE, keys.size())).stream()
                    .map(ZipCode::new).toList();
            var found = repository.findByZipCodes(batch).stream()
                    .collect(Collectors.toMap(a -> a.zipCode().digits(), Function.identity()));
            notInBase += batch.size() - found.size();
            for (var address : found.values()) {
                if (address.streetSource() != DataSource.LEGACY_SEED) {
                    alreadyFixed++;
                    continue;
                }
                var result = streetNameRepair.repair(address.street(),
                        candidatesByZipCode.get(address.zipCode().digits()));
                if (result.isEmpty()) {
                    noMatch++;
                    continue;
                }
                repository.updateStreet(address.id(), result.get().street(), address.streetDetail(), DataSource.CNEFE);
                if (result.get().kind() == StreetNameRepair.Kind.CONFIRMED) {
                    confirmed++;
                } else {
                    fixed++;
                }
            }
        }
        return new StreetRepairReport(keys.size(), notInBase, alreadyFixed, confirmed, fixed, noMatch);
    }

    private static Optional<ZipCode> toZipCode(String raw) {
        try {
            return Optional.of(ZipCode.of(raw));
        } catch (InvalidZipCodeException e) {
            return Optional.empty();
        }
    }
}
