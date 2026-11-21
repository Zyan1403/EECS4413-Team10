package ca.yorku.eecs4413.estore.controller.dto;

import ca.yorku.eecs4413.estore.model.User;

/** The User shape from the API contract. Never includes the password hash. */
public record UserResponse(long id, String email, String firstName, String lastName, String role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.id(), user.email(), user.firstName(), user.lastName(), user.role());
    }
}
