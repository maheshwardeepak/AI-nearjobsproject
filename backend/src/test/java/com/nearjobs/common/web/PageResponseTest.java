package com.nearjobs.common.web;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PageResponseTest {

    @Test
    void mapsPageContentAndPagingMetadata() {
        final Page<Integer> page = new PageImpl<>(List.of(1, 2, 3), PageRequest.of(0, 3), 9);
        final PageResponse<String> resp = PageResponse.from(page, i -> "n" + i);

        assertThat(resp.items()).containsExactly("n1", "n2", "n3");
        assertThat(resp.page()).isZero();
        assertThat(resp.size()).isEqualTo(3);
        assertThat(resp.total()).isEqualTo(9);
        assertThat(resp.totalPages()).isEqualTo(3);
        assertThat(resp.hasNext()).isTrue();
        assertThat(resp.hasPrev()).isFalse();
    }

    @Test
    void identityMappingPreservesElements() {
        final Page<String> page = new PageImpl<>(List.of("a", "b"), PageRequest.of(1, 2), 4);
        final PageResponse<String> resp = PageResponse.of(page);
        assertThat(resp.items()).containsExactly("a", "b");
        assertThat(resp.hasPrev()).isTrue();
        assertThat(resp.hasNext()).isFalse();
    }
}
