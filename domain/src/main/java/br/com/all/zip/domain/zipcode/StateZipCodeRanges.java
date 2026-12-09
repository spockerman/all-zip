package br.com.all.zip.domain.zipcode;

import java.util.List;
import java.util.Map;

/**
 * Faixas de CEP de cada UF, segundo os Correios. Um CEP fora da faixa da UF da cidade é suspeito:
 * em geral, erro de digitação na origem (por exemplo, no CNEFE). O CEP continua na base.
 */
public final class StateZipCodeRanges {

    private record Range(int first, int last) {

        boolean contains(int code) {
            return code >= first && code <= last;
        }
    }

    private static final Map<String, List<Range>> RANGES = Map.ofEntries(
            Map.entry("SP", List.of(new Range(1_000_000, 19_999_999))),
            Map.entry("RJ", List.of(new Range(20_000_000, 28_999_999))),
            Map.entry("ES", List.of(new Range(29_000_000, 29_999_999))),
            Map.entry("MG", List.of(new Range(30_000_000, 39_999_999))),
            Map.entry("BA", List.of(new Range(40_000_000, 48_999_999))),
            Map.entry("SE", List.of(new Range(49_000_000, 49_999_999))),
            Map.entry("PE", List.of(new Range(50_000_000, 56_999_999))),
            Map.entry("AL", List.of(new Range(57_000_000, 57_999_999))),
            Map.entry("PB", List.of(new Range(58_000_000, 58_999_999))),
            Map.entry("RN", List.of(new Range(59_000_000, 59_999_999))),
            Map.entry("CE", List.of(new Range(60_000_000, 63_999_999))),
            Map.entry("PI", List.of(new Range(64_000_000, 64_999_999))),
            Map.entry("MA", List.of(new Range(65_000_000, 65_999_999))),
            Map.entry("PA", List.of(new Range(66_000_000, 68_899_999))),
            Map.entry("AP", List.of(new Range(68_900_000, 68_999_999))),
            Map.entry("AM", List.of(new Range(69_000_000, 69_299_999), new Range(69_400_000, 69_899_999))),
            Map.entry("RR", List.of(new Range(69_300_000, 69_399_999))),
            Map.entry("AC", List.of(new Range(69_900_000, 69_999_999))),
            Map.entry("DF", List.of(new Range(70_000_000, 72_799_999), new Range(73_000_000, 73_699_999))),
            Map.entry("GO", List.of(new Range(72_800_000, 72_999_999), new Range(73_700_000, 76_799_999))),
            Map.entry("RO", List.of(new Range(76_800_000, 76_999_999))),
            Map.entry("TO", List.of(new Range(77_000_000, 77_999_999))),
            Map.entry("MT", List.of(new Range(78_000_000, 78_899_999))),
            Map.entry("MS", List.of(new Range(79_000_000, 79_999_999))),
            Map.entry("PR", List.of(new Range(80_000_000, 87_999_999))),
            Map.entry("SC", List.of(new Range(88_000_000, 89_999_999))),
            Map.entry("RS", List.of(new Range(90_000_000, 99_999_999))));

    private StateZipCodeRanges() {
    }

    /**
     * @return {@code true} se o CEP está fora das faixas da UF; {@code false} se está dentro ou se a UF
     *         é desconhecida (sem como conferir)
     */
    public static boolean isOutOfRange(String stateInitials, ZipCode zipCode) {
        if (stateInitials == null || zipCode == null) {
            return false;
        }
        var ranges = RANGES.get(stateInitials.toUpperCase(java.util.Locale.ROOT));
        if (ranges == null) {
            return false;
        }
        int code = Integer.parseInt(zipCode.digits());
        return ranges.stream().noneMatch(r -> r.contains(code));
    }
}
