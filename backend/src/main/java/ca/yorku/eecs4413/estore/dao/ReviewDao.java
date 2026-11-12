package ca.yorku.eecs4413.estore.dao;

import java.util.List;
import java.util.Optional;

import ca.yorku.eecs4413.estore.model.Review;

/** Data access for the {@code reviews} table (bonus feature). */
public interface ReviewDao {

    /**
     * Saves a review; {@code id} and {@code createdAt} of the argument are ignored. Throws
     * {@code DuplicateKeyException} if this user already reviewed this item.
     */
    long insert(Review review);

    /** The reviews of one item, newest first. */
    List<Review> findByItemId(long itemId);

    /** This user's review of this item, if they wrote one. */
    Optional<Review> findByItemAndUser(long itemId, long userId);
}
