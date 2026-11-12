package ca.yorku.eecs4413.estore.model;

import java.time.Instant;

/**
 * A customer or an administrator. Mirrors one row of the {@code users} table.
 *
 * @param id           null before the user is saved
 * @param email        stored as typed; the database treats emails as unique ignoring case
 * @param passwordHash BCrypt hash, never the password itself
 * @param role         {@code CUSTOMER} or {@code ADMIN}
 * @param createdAt    null before the user is saved
 */
public record User(
        Long id,
        String email,
        String passwordHash,
        String firstName,
        String lastName,
        String phone,
        String role,
        Instant createdAt,
        Instant updatedAt) {
}
