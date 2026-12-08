package br.com.all.zip.domain.zipcode;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Busca parcial de logradouro. O texto é quebrado em palavras e todas precisam aparecer no
 * nome, sem diferenciar acentos e maiúsculas ("felipe antonio" acha "Rua Felipe Antônio").
 *
 * @param terms  palavras normalizadas (sem acento, minúsculas), cada uma com pelo menos 2 letras
 * @param cityId cidade opcional
 */
public record StreetQuery(String text, List<String> terms, Integer cityId) {

    public static final int MIN_LENGTH = 3;

    public StreetQuery {
        terms = List.copyOf(terms);
    }

    public static StreetQuery of(String text, Integer cityId) {
        if (text == null || text.strip().length() < MIN_LENGTH) {
            throw new IllegalArgumentException("Search text must have at least " + MIN_LENGTH + " characters");
        }
        var stripped = text.strip();
        var terms = Arrays.stream(normalize(stripped).split("[^\\p{Alnum}]+"))
                .filter(t -> t.length() >= 2 || t.chars().allMatch(Character::isDigit) && !t.isEmpty())
                .distinct()
                .toList();
        if (terms.isEmpty()) {
            throw new IllegalArgumentException("Search text must have a word with at least 2 letters");
        }
        return new StreetQuery(stripped, terms, cityId);
    }

    /** Sem acento e minúsculo, como a função search_text do banco. */
    public static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
    }
}
