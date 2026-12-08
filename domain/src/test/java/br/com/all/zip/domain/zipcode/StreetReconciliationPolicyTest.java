package br.com.all.zip.domain.zipcode;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StreetReconciliationPolicyTest {

    private final StreetReconciliationPolicy policy = new StreetReconciliationPolicy();

    @Test
    void keepsLocalWhenExternalIsEmpty() {
        assertThat(policy.decide("Rua A", null).shouldUpdate()).isFalse();
        assertThat(policy.decide("Rua A", "  ").shouldUpdate()).isFalse();
    }

    @Test
    void updatesWhenLocalIsEmpty() {
        var decision = policy.decide(null, "Rua Felipe Antônio");
        assertThat(decision.shouldUpdate()).isTrue();
        assertThat(decision.confidence()).isEqualTo(1.0);
    }

    @Test
    void updatesWhenStreetsDiffer() {
        assertThat(policy.decide("Rua Felipe Ant", "Rua Felipe Antônio").shouldUpdate()).isTrue();
    }

    @Test
    void ignoresAccentsCaseAndStreetTypeWhenComparing() {
        var decision = policy.decide("RUA JOSE BONIFACIO", "Avenida José Bonifácio");
        assertThat(decision.shouldUpdate()).isFalse();
        assertThat(decision.reason()).isNotBlank();
    }
}
