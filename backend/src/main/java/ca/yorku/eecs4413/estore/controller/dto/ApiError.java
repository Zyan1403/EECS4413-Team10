package ca.yorku.eecs4413.estore.controller.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Error body returned by every endpoint: {@code { "error": { "code": "...", "message": "..." } }}.
 * Some errors add a {@code details} list saying exactly what was wrong, e.g. which cart lines
 * are short of stock; it is left out when empty.
 */
public record ApiError(Detail error) {

    public record Detail(String code, String message,
            @JsonInclude(JsonInclude.Include.NON_EMPTY) List<?> details) {
    }

    public static ApiError of(String code, String message) {
        return of(code, message, List.of());
    }

    public static ApiError of(String code, String message, List<?> details) {
        return new ApiError(new Detail(code, message, List.copyOf(details)));
    }
}
