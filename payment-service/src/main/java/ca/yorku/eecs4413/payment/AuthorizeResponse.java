package ca.yorku.eecs4413.payment;

import com.fasterxml.jackson.annotation.JsonInclude;

/** {@code {"approved":true,"reference":"PAY-..."}} or {@code {"approved":false,"reason":"DECLINED"}}. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AuthorizeResponse(boolean approved, String reference, String reason) {

    public static AuthorizeResponse approved(String reference) {
        return new AuthorizeResponse(true, reference, null);
    }

    public static AuthorizeResponse denied(String reason) {
        return new AuthorizeResponse(false, null, reason);
    }
}
