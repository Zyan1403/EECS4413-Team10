package ca.yorku.eecs4413.estore.dao;

import java.util.List;

import ca.yorku.eecs4413.estore.model.WishlistItem;

/** Data access for the {@code wishlist_items} table (bonus feature). */
public interface WishlistDao {

    /** The user's wish list, newest first. */
    List<WishlistItem> findByUserId(long userId);

    /** Adds a product. Returns false if it was already on the list. */
    boolean add(long userId, long itemId);

    /** Removes a product. Returns false if it was not on the list. */
    boolean remove(long userId, long itemId);
}
