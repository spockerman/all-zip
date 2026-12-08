package br.com.all.zip.domain.page;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageTest {

    @Test
    void pageQueryComputesOffsetAndValidates() {
        assertThat(new PageQuery(2, 50).offset()).isEqualTo(100);
        assertThatThrownBy(() -> new PageQuery(-1, 10)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PageQuery(0, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PageQuery(0, PageQuery.MAX_SIZE + 1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void pageResultMapsAndCountsPages() {
        var page = new PageResult<>(List.of(1, 2), 0, 2, 5);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.map(String::valueOf).items()).containsExactly("1", "2");
    }
}
