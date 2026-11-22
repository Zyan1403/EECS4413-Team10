package ca.yorku.eecs4413.estore.service;

import java.util.List;

import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;

/** An order together with its product lines, as shown in purchase history and on the order summary. */
public record OrderDetails(Order order, List<OrderItem> lines) {
}
