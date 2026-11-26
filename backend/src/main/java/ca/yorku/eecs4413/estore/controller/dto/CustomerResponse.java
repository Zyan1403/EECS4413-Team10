package ca.yorku.eecs4413.estore.controller.dto;

import java.time.Instant;

import ca.yorku.eecs4413.estore.model.User;

/** One row of the admin customer list. Never includes the password hash. */
public record CustomerResponse(
        long id,
        String email,
        String firstName,
        String lastName,
        String phone,
        String role,
        Instant createdAt) {

    public static CustomerResponse from(User u) {
        return new CustomerResponse(u.id(), u.email(), u.firstName(), u.lastName(), u.phone(), u.role(),
                u.createdAt());
    }
}
