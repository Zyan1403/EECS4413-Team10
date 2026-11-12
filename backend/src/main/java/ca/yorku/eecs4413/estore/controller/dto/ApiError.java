package ca.yorku.eecs4413.estore.controller.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Error body returned by every endpoint:
 * {@code { "error": { "code": "...", "message": "...", "details": [ { "field": "...", "message": "..." } ] } }}.
 * {@code details} is left out unless there are per-field problems.
 */
public record ApiError(Detail error) {

    @JsonInclude(JsonInclude.Include.NON_EMPTY)
    public record Detail(String code, String message, List<FieldDetail> details) {
    }

    public record FieldDetail(String field, String message) {
    }

    public static ApiError of(String code, String message) {
        return new ApiError(new Detail(code, message, null));
    }

    public static ApiError of(String code, String message, List<FieldDetail> details) {
        return new ApiError(new Detail(code, message, details));
    }
}
