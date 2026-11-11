package ca.yorku.eecs4413.estore.controller.dto;

/** Error body returned by every endpoint: {@code { "error": { "code": "...", "message": "..." } }}. */
public record ApiError(Detail error) {

    public record Detail(String code, String message) {
    }

    public static ApiError of(String code, String message) {
        return new ApiError(new Detail(code, message));
    }
}
