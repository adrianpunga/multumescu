package dev.ipath.multumescu.listing.domain;

import java.util.List;
import java.util.function.Function;

public record PageResult<T>(List<T> content, int page, int size, long totalElements) {
    public PageResult { content = List.copyOf(content); }

    public int totalPages() { return (int) Math.ceil((double) totalElements / size); }
    public boolean first() { return page == 0; }
    public boolean last() { return page + 1 >= totalPages(); }

    public <R> PageResult<R> map(Function<T, R> mapper) {
        return new PageResult<>(content.stream().map(mapper).toList(), page, size, totalElements);
    }
}
