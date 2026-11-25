package ca.yorku.eecs4413.estore.model;

/**
 * The orders the catalog can be listed in (C15–C17). The DAO maps each value to a fixed
 * {@code ORDER BY} clause, so nothing a user types ever reaches the SQL.
 */
public enum ItemSort {

    /** Name A–Z. The default. */
    NAME_ASC,

    /** Name Z–A. */
    NAME_DESC,

    /** Cheapest first. */
    PRICE_ASC,

    /** Most expensive first. */
    PRICE_DESC
}
