package br.com.all.zip.domain.zipcode;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Corrige o logradouro da carga antiga, que foi cortada no primeiro caractere acentuado
 * ("Rua Felipe Ant", "Pra"), usando os nomes que o CNEFE tem para o mesmo CEP.
 *
 * <ul>
 *   <li>Nome do CNEFE igual ao da carga, ignorando acento e caixa: {@link Kind#CONFIRMED}.</li>
 *   <li>Nome do CNEFE mais longo que começa com o texto da carga: {@link Kind#TRUNCATION_FIXED}.
 *       Tem preferência o nome cujo próximo caractere é acentuado (onde o corte aconteceu);
 *       depois, o nome mais frequente no CEP.</li>
 *   <li>Nenhum candidato: sem correção.</li>
 * </ul>
 *
 * Nomes do CNEFE em maiúsculas são convertidos para a caixa usual ("Rua da Praça").
 */
public final class StreetNameRepair {

    private static final Set<String> LOWERCASE_WORDS = Set.of("a", "as", "o", "os", "da", "das", "de", "do",
            "dos", "e", "em", "na", "nas", "no", "nos");

    public enum Kind { CONFIRMED, TRUNCATION_FIXED }

    public record Result(String street, Kind kind) {
    }

    /**
     * @param legacyStreet logradouro da carga antiga, sem o trecho dos Correios
     * @param candidates   nomes completos do CNEFE para o mesmo CEP, com a quantidade de endereços
     */
    public Optional<Result> repair(String legacyStreet, Map<String, Integer> candidates) {
        if (legacyStreet == null || legacyStreet.isBlank() || candidates == null || candidates.isEmpty()) {
            return Optional.empty();
        }
        var legacy = legacyStreet.strip();
        var legacyKey = fold(legacy);

        var exact = candidates.entrySet().stream()
                .filter(e -> fold(e.getKey()).equals(legacyKey))
                .max(Map.Entry.comparingByValue());
        if (exact.isPresent()) {
            return Optional.of(new Result(caseLike(exact.get().getKey()), Kind.CONFIRMED));
        }

        Comparator<Map.Entry<String, Integer>> preference = Comparator
                .comparing((Map.Entry<String, Integer> e) -> cutBeforeAccent(e.getKey().strip(), legacy.length()))
                .thenComparing(Map.Entry::getValue)
                .thenComparing(Map.Entry::getKey, Comparator.reverseOrder());

        return candidates.entrySet().stream()
                .filter(e -> {
                    var key = fold(e.getKey());
                    return key.length() > legacyKey.length() && key.startsWith(legacyKey);
                })
                .max(preference)
                .map(e -> new Result(restore(legacy, e.getKey().strip()), Kind.TRUNCATION_FIXED));
    }

    /** Logradouro mais frequente entre os candidatos, na caixa usual; empate vai para a ordem alfabética. */
    public Optional<String> mostFrequent(Map<String, Integer> candidates) {
        if (candidates == null) {
            return Optional.empty();
        }
        return candidates.entrySet().stream()
                .filter(e -> e.getKey() != null && !e.getKey().isBlank())
                .max(Map.Entry.<String, Integer>comparingByValue()
                        .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))
                .map(e -> caseLike(e.getKey()));
    }

    /**
     * Nome do CNEFE em caixa mista é usado como está. Em maiúsculas, mantém o trecho da carga
     * (que já tem a caixa usual) e completa com o restante convertido.
     */
    private static String restore(String legacy, String candidate) {
        var full = caseLike(candidate);
        if (!isUpperCase(candidate.strip()) || full.length() <= legacy.length()) {
            return full;
        }
        return legacy + full.substring(legacy.length());
    }

    private static boolean cutBeforeAccent(String candidate, int position) {
        return position < candidate.length() && candidate.charAt(position) > 127;
    }

    private static String caseLike(String name) {
        var stripped = name.strip().replaceAll("\\s+", " ");
        if (!isUpperCase(stripped)) {
            return stripped;
        }
        var words = stripped.toLowerCase(Locale.ROOT).split(" ");
        var result = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            var word = words[i];
            if (i > 0) {
                result.append(' ');
            }
            if (i > 0 && LOWERCASE_WORDS.contains(word)) {
                result.append(word);
            } else if (!word.isEmpty()) {
                result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
        }
        return result.toString();
    }

    private static boolean isUpperCase(String value) {
        return value.equals(value.toUpperCase(Locale.ROOT)) && !value.equals(value.toLowerCase(Locale.ROOT));
    }

    static String fold(String value) {
        var noAccents = Normalizer.normalize(value.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
