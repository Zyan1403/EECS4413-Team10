package ca.yorku.eecs4413.estore.service;

/** One line of a guest cart as the browser keeps it: just the product and how many. */
public record GuestCartLine(long itemId, int quantity) {
}
