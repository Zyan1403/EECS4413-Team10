package ca.yorku.eecs4413.estore.dao;

import java.util.List;
import java.util.Optional;

import ca.yorku.eecs4413.estore.model.Address;

/**
 * Data access for the {@code addresses} table. The database allows at most one default
 * address per user and kind, so a service that saves a new default must first call
 * {@link #unsetDefault}, inside the same transaction.
 */
public interface AddressDao {

    /** Saves a new address; {@code id} and {@code createdAt} of the argument are ignored. */
    long insert(Address address);

    Optional<Address> findById(long id);

    /** All of a user's addresses, oldest first. */
    List<Address> findByUserId(long userId);

    /** The user's default address of this kind ({@code SHIPPING} or {@code BILLING}). */
    Optional<Address> findDefault(long userId, String kind);

    /**
     * Overwrites the address's fields (not its owner), only if it belongs to
     * {@code address.userId()}. Returns false if nothing matched.
     */
    boolean update(Address address);

    /** Makes the user's address of this kind non-default, so another can become the default. */
    void unsetDefault(long userId, String kind);

    /** Deletes the address if it belongs to this user. Returns false if nothing matched. */
    boolean delete(long id, long userId);
}
