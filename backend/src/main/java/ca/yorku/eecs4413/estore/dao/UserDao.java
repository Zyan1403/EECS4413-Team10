package ca.yorku.eecs4413.estore.dao;

import java.util.List;
import java.util.Optional;

import ca.yorku.eecs4413.estore.model.User;

/** Data access for the {@code users} table. */
public interface UserDao {

    /**
     * Saves a new user; {@code id}, {@code createdAt} and {@code updatedAt} of the argument
     * are ignored. Throws {@code DuplicateKeyException} if the email is already registered
     * (ignoring case); the service turns that into a 409.
     *
     * @return the new user's id
     */
    long insert(User user);

    Optional<User> findById(long id);

    /** The user with this email, ignoring case, or empty if there is none. */
    Optional<User> findByEmail(String email);

    /**
     * Customers (role {@code CUSTOMER}; admins are left out) whose name or email contains
     * {@code query} (ignoring case), ordered by id. A null or blank query matches every customer.
     */
    List<User> search(String query, int limit, int offset);

    /** How many customers {@link #search} matches, for paging. */
    long count(String query);

    /** Changes the name and phone. Returns false if there is no such user. */
    boolean updateProfile(long id, String firstName, String lastName, String phone);
}
