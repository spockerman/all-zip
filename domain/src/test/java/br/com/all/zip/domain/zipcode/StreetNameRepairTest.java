package br.com.all.zip.domain.zipcode;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class StreetNameRepairTest {

    private final StreetNameRepair repair = new StreetNameRepair();

    @Test
    void completesNameCutAtFirstAccent() {
        var result = repair.repair("Rua Felipe Ant", Map.of("RUA FELIPE ANTÔNIO", 12)).orElseThrow();
        assertThat(result.street()).isEqualTo("Rua Felipe Antônio");
        assertThat(result.kind()).isEqualTo(StreetNameRepair.Kind.TRUNCATION_FIXED);
    }

    @Test
    void usesMixedCaseNameAsIs() {
        var result = repair.repair("Pra", Map.of("Praça da Sé", 3)).orElseThrow();
        assertThat(result.street()).isEqualTo("Praça da Sé");
    }

    @Test
    void lowercasesConnectorsOfUppercaseNames() {
        var result = repair.repair("Pra", Map.of("PRAÇA DA SÉ", 3)).orElseThrow();
        assertThat(result.street()).isEqualTo("Praça da Sé");
    }

    @Test
    void prefersCandidateCutRightBeforeAnAccent() {
        var result = repair.repair("Rua Jos", Map.of(
                "RUA JOSEFINA SILVA", 50,
                "RUA JOSÉ BONIFÁCIO", 2)).orElseThrow();
        assertThat(result.street()).isEqualTo("Rua José Bonifácio");
    }

    @Test
    void fallsBackToMostFrequentPrefixWhenSourceHasNoAccents() {
        var result = repair.repair("Rua Jos", Map.of(
                "RUA JOSE BONIFACIO", 9,
                "RUA JOSEFINA SILVA", 1)).orElseThrow();
        assertThat(result.street()).isEqualTo("Rua Jose Bonifacio");
    }

    @Test
    void confirmsEqualNameIgnoringAccentsAndCase() {
        var result = repair.repair("Rua Duque de Caxias", Map.of("RUA DUQUE DE CAXIAS", 40)).orElseThrow();
        assertThat(result.kind()).isEqualTo(StreetNameRepair.Kind.CONFIRMED);
        assertThat(result.street()).isEqualTo("Rua Duque de Caxias");
    }

    @Test
    void noRepairWithoutCompatibleCandidate() {
        assertThat(repair.repair("Rua Felipe Ant", Map.of("AVENIDA DOS AUTONOMISTAS", 10))).isEmpty();
        assertThat(repair.repair("Rua", Map.of())).isEmpty();
        assertThat(repair.repair(" ", Map.of("RUA A", 1))).isEmpty();
        assertThat(repair.repair(null, Map.of("RUA A", 1))).isEmpty();
        assertThat(repair.repair("Rua", null)).isEmpty();
    }

    @Test
    void mostFrequentNameInTheUsualCase() {
        var repair = new StreetNameRepair();
        assertThat(repair.mostFrequent(java.util.Map.of("RUA DA PRAÇA", 3, "TRAVESSA NOVA", 1)))
                .contains("Rua da Praça");
        assertThat(repair.mostFrequent(java.util.Map.of("RUA BETA", 2, "RUA ALFA", 2))).contains("Rua Alfa");
        assertThat(repair.mostFrequent(java.util.Map.of(" ", 5))).isEmpty();
        assertThat(repair.mostFrequent(null)).isEmpty();
    }
}
