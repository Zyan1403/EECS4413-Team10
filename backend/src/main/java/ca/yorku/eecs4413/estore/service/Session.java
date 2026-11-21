package ca.yorku.eecs4413.estore.service;

import java.time.Duration;

import ca.yorku.eecs4413.estore.model.User;

/**
 * The result of a successful login: the user, and the signed token that proves it.
 *
 * @param token    goes in the {@code AUTH_TOKEN} cookie; never shown to page scripts
 * @param validFor how long the token is accepted, so the cookie can expire at the same time
 */
public record Session(User user, String token, Duration validFor) {

    /** Never print the token, e.g. in a log line or a failed test. */
    @Override
    public String toString() {
        return "Session[user=" + user.email() + ", token=***, validFor=" + validFor + "]";
    }
}
