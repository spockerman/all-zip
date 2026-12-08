package br.com.all.zip.domain.cities;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Liga uma cidade da base ao município do IBGE pelo nome e pela UF, ignorando acento,
 * caixa, apóstrofo e hífen. Localidades que não são municípios ficam sem par.
 */
public final class MunicipalityMatcher {

    private final Map<String, Municipality> byKey = new HashMap<>();

    public MunicipalityMatcher(List<Municipality> municipalities) {
        municipalities.forEach(m -> byKey.put(key(m.stateInitials(), m.name()), m));
    }

    public Optional<Municipality> match(City city) {
        if (city.stateInitials() == null || city.name() == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byKey.get(key(city.stateInitials(), city.name())));
    }

    static String key(String stateInitials, String name) {
        var folded = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
        return stateInitials.toUpperCase(Locale.ROOT) + ":" + folded;
    }
}
