package ca.yorku.eecs4413.estore.dao;

import java.util.List;

import ca.yorku.eecs4413.estore.model.CartItem;

/** Data access for the {@code cart_items} table: a signed-in user's cart. */
public interface CartDao {

    /** The user's cart lines, oldest first. */
    List<CartItem> findByUserId(long userId);

    /** Sets the quantity of a product in the cart, adding the line if it is not there yet. */
    void setQuantity(long userId, long itemId, int quantity);

    /**
     * Adds to the quantity of a product already in the cart, or adds the line if it is not
     * there. Used to merge a guest cart into the saved one.
     */
    void addQuantity(long userId, long itemId, int quantity);

    /** Removes one product from the cart. Returns false if it was not there. */
    boolean remove(long userId, long itemId);

    /** Empties the cart. Returns how many lines were removed. */
    int clear(long userId);
}
