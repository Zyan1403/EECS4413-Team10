package ca.yorku.eecs4413.estore.service;

import java.util.List;

import org.springframework.stereotype.Service;

import ca.yorku.eecs4413.estore.dao.OrderDao;
import ca.yorku.eecs4413.estore.model.Order;

/**
 * Ordering component. For now: a customer's purchase history (C08). Checkout (T33) will add
 * placing orders here.
 */
@Service
public class OrderService {

    private final OrderDao orderDao;

    public OrderService(OrderDao orderDao) {
        this.orderDao = orderDao;
    }

    /**
     * One page of the user's orders, newest first, each with its lines. Denied payment
     * attempts are not part of the history.
     *
     * @throws BadRequestException if the paging parameters are out of range
     */
    public PageResult<OrderDetails> purchaseHistory(long userId, int page, int size) {
        int offset = PageResult.checkParameters(page, size);
        List<OrderDetails> orders = orderDao.findByUserId(userId, size, offset).stream()
                .map(this::withLines)
                .toList();
        return new PageResult<>(orders, page, size, orderDao.countByUserId(userId));
    }

    /**
     * One of the user's own orders.
     *
     * @throws NotFoundException if there is no such order, it belongs to someone else, or it is
     *                           a denied payment attempt (the same answer each time, so other
     *                           customers' order ids can't be discovered)
     */
    public OrderDetails customerOrder(long userId, long orderId) {
        Order order = orderDao.findById(orderId)
                .filter(o -> o.userId() == userId && !"PAYMENT_DENIED".equals(o.status()))
                .orElseThrow(() -> new NotFoundException("Order " + orderId + " not found"));
        return withLines(order);
    }

    private OrderDetails withLines(Order order) {
        return new OrderDetails(order, orderDao.findLines(order.id()));
    }
}
