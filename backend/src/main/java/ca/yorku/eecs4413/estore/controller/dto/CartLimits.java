package ca.yorku.eecs4413.estore.controller.dto;

/** Upper bounds on cart requests, so one request can't ask for an absurd amount of work. */
final class CartLimits {

    /** Most units of one product a single request may add or set. */
    static final int MAX_QUANTITY = 99;

    /** Most lines a guest cart may send. */
    static final int MAX_LINES = 100;

    private CartLimits() {
    }
}
