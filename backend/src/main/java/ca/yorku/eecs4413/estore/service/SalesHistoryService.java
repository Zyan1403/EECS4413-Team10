package ca.yorku.eecs4413.estore.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import ca.yorku.eecs4413.estore.dao.OrderDao;
import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.User;

/**
 * Admin sales history (A01–A05, T37): every customer's orders, filtered by customer, product
 * and date, and one order's full details with who placed it.
 *
 * <p>Unlike a customer's own purchase history, this shows every order the store has, including
 * denied payment attempts ({@code PAYMENT_DENIED}), so the admin sees what really happened.
 */
@Service
public class SalesHistoryService {

    /** Earliest and latest dates a filter accepts; outside these the database can't compare them. */
    static final LocalDate EARLIEST_DATE = LocalDate.of(1, 1, 1);
    static final LocalDate LATEST_DATE = LocalDate.of(9999, 12, 31);

    private final OrderDao orderDao;
    private final UserDao userDao;

    public SalesHistoryService(OrderDao orderDao, UserDao userDao) {
        this.orderDao = orderDao;
        this.userDao = userDao;
    }

    /**
     * One page of orders, newest first, each with its lines and the customer who placed it.
     * Every filter is optional (null means any).
     *
     * @param customerId only this customer's orders
     * @param itemId     only orders that contain this product
     * @param from       only orders placed on or after this day (UTC)
     * @param to         only orders placed on or before this day (UTC)
     * @throws BadRequestException if {@code from} is after {@code to}, a date is out of range,
     *                             or the paging parameters are out of range
     */
    public PageResult<Sale> salesHistory(Long customerId, Long itemId, LocalDate from, LocalDate to,
            int page, int size) {
        int offset = PageResult.checkParameters(page, size);
        checkDate("from", from);
        checkDate("to", to);
        if (from != null && to != null && from.isAfter(to)) {
            throw invalid("from", "must be on or before 'to'");
        }

        Map<Long, Optional<User>> customers = new HashMap<>();
        List<Sale> sales = orderDao.search(customerId, itemId, from, to, size, offset).stream()
                .map(order -> toSale(order, customers))
                .toList();
        return new PageResult<>(sales, page, size, orderDao.count(customerId, itemId, from, to));
    }

    /**
     * One order with its lines and customer, whatever its status.
     *
     * @throws NotFoundException if there is no such order
     */
    public Sale order(long orderId) {
        Order order = orderDao.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order " + orderId + " not found"));
        return toSale(order, new HashMap<>());
    }

    /** Looks each customer up once per page, however many of their orders it holds. */
    private Sale toSale(Order order, Map<Long, Optional<User>> customers) {
        User customer = customers.computeIfAbsent(order.userId(), userDao::findById).orElse(null);
        return new Sale(new OrderDetails(order, orderDao.findLines(order.id())), customer);
    }

    private static void checkDate(String field, LocalDate date) {
        if (date != null && (date.isBefore(EARLIEST_DATE) || date.isAfter(LATEST_DATE))) {
            throw invalid(field, "must be between " + EARLIEST_DATE + " and " + LATEST_DATE);
        }
    }

    private static BadRequestException invalid(String field, String message) {
        return new BadRequestException(field + ": " + message, List.of(new FieldProblem(field, message)));
    }

    /**
     * An order as the admin sees it.
     *
     * @param customer who placed it; null only if the account no longer exists (orders keep
     *                 their user, so this should not happen)
     */
    public record Sale(OrderDetails details, User customer) {
    }
}
