package dev.ipath.multumescu.listing.api;

import java.util.List;
import dev.ipath.multumescu.listing.domain.PageResult;

public record PageResponse<T>(List<T> content, int page, int size, long totalElements,
                              int totalPages, boolean first, boolean last) {
    public static <T> PageResponse<T> from(PageResult<T> result) {
        return new PageResponse<>(result.content(), result.page(), result.size(),
                result.totalElements(), result.totalPages(), result.first(), result.last());
    }
}
