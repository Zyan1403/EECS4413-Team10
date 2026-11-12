package ca.yorku.eecs4413.estore.dao;

import java.util.List;
import java.util.Optional;

import ca.yorku.eecs4413.estore.model.PaymentMethod;

/**
 * Data access for the {@code payment_methods} table. The database allows at most one default
 * card per user, so a service that saves a new default must first call {@link #unsetDefault},
 * inside the same transaction.
 */
public interface PaymentMethodDao {

    /** Saves a new card; {@code id} and {@code createdAt} of the argument are ignored. */
    long insert(PaymentMethod card);

    /** All of a user's saved cards, oldest first. */
    List<PaymentMethod> findByUserId(long userId);

    /** The user's default card, if they have one. */
    Optional<PaymentMethod> findDefault(long userId);

    /** Makes the user's cards non-default, so another can become the default. */
    void unsetDefault(long userId);

    /** Deletes the card if it belongs to this user. Returns false if nothing matched. */
    boolean delete(long id, long userId);
}
