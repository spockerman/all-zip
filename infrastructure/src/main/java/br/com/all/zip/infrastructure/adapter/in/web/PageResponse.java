package br.com.all.zip.infrastructure.adapter.in.web;

import br.com.all.zip.domain.page.PageResult;

import java.util.List;

public record PageResponse<T>(List<T> items, int page, int size, long totalItems, long totalPages) {

    static <T> PageResponse<T> from(PageResult<T> result) {
        return new PageResponse<>(result.items(), result.page(), result.size(), result.totalItems(),
                result.totalPages());
    }
}
