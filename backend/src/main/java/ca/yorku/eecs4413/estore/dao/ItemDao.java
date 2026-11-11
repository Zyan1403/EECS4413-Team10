package ca.yorku.eecs4413.estore.dao;

import java.util.List;
import java.util.Optional;

import ca.yorku.eecs4413.estore.model.Item;

/** Data access for the {@code items} table. */
public interface ItemDao {

    /** All items, ordered by id. */
    List<Item> findAll();

    /** The item with this id, or empty if there is none. */
    Optional<Item> findById(long id);
}
