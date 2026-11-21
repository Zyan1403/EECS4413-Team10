package ca.yorku.eecs4413.estore.service;

/**
 * Who sent a request, as read from their login token. Controllers receive it with
 * {@code @AuthenticationPrincipal}.
 *
 * @param role {@code CUSTOMER} or {@code ADMIN}
 */
public record SignedInUser(long id, String email, String role) {
}
