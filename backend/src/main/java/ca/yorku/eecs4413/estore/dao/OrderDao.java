package ca.yorku.eecs4413.estore.dao;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;

/**
 * Data access for the {@code orders} and {@code order_items} tables. Checkout calls
 * {@link #insert} and then {@link #insertLine} for each product, inside one transaction.
 */
public interface OrderDao {

    /** Saves an order; {@code id} and {@code createdAt} of the argument are ignored. */
    long insert(Order order);

    /** Saves one product line; {@code id} of the argument is ignored. */
    void insertLine(OrderItem line);

    Optional<Order> findById(long id);

    /** The lines of an order, in the order they were saved. */
    List<OrderItem> findLines(long orderId);

    /**
     * A customer's purchase history, newest first. Denied payment attempts ({@code
     * PAYMENT_DENIED}, kept only for the bonus feature) are left out; {@link #search} shows them.
     */
    List<Order> findByUserId(long userId, int limit, int offset);

    /** How many orders {@link #findByUserId} returns in total, for paging. */
    long countByUserId(long userId);

    /**
     * Sales history for the admin, newest first. Every filter is optional (null means any):
     * {@code customerId} is the buyer, {@code itemId} keeps orders containing that product,
     * and {@code from} and {@code to} are inclusive dates in UTC.
     */
    List<Order> search(Long customerId, Long itemId, LocalDate from, LocalDate to, int limit, int offset);

    /** How many orders {@link #search} matches with the same filters, for paging. */
    long count(Long customerId, Long itemId, LocalDate from, LocalDate to);
}
