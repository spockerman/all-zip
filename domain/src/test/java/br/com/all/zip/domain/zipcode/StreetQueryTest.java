package br.com.all.zip.domain.zipcode;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StreetQueryTest {

    @Test
    void splitsIntoNormalizedWords() {
        var query = StreetQuery.of("  Felipe ANTÔNIO, de 7 ", 9924);

        assertThat(query.text()).isEqualTo("Felipe ANTÔNIO, de 7");
        assertThat(query.terms()).containsExactly("felipe", "antonio", "de", "7");
        assertThat(query.cityId()).isEqualTo(9924);
    }

    @Test
    void dropsSingleLettersAndRepeatedWords() {
        assertThat(StreetQuery.of("rua a rua sé", null).terms()).containsExactly("rua", "se");
    }

    @Test
    void rejectsShortText() {
        assertThatThrownBy(() -> StreetQuery.of(" ab ", null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> StreetQuery.of(null, null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsTextWithoutWords() {
        assertThatThrownBy(() -> StreetQuery.of("a - b", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("2 letters");
    }

    @Test
    void normalizeRemovesAccentsAndCase() {
        assertThat(StreetQuery.normalize("Praça da SÉ")).isEqualTo("praca da se");
    }
}
