package ca.yorku.eecs4413.estore.controller.dto;

import java.util.List;
import java.util.function.Function;

import ca.yorku.eecs4413.estore.service.PageResult;

/**
 * The Page shape from the API contract, used by every paged list:
 * {@code { "content": [], "page": 0, "size": 20, "totalElements": 34, "totalPages": 2 }}.
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    /** Converts each item of a service page with {@code toResponse}, e.g. {@code OrderResponse::from}. */
    public static <S, T> PageResponse<T> from(PageResult<S> result, Function<S, T> toResponse) {
        return new PageResponse<>(result.content().stream().map(toResponse).toList(),
                result.page(), result.size(), result.totalElements(), result.totalPages());
    }
}
