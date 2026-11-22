package ca.yorku.eecs4413.estore.controller.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;
import ca.yorku.eecs4413.estore.service.OrderDetails;

/**
 * The Order shape from the API contract. Names and prices are the copies taken at purchase
 * time, so later catalog changes don't rewrite old orders.
 */
public record OrderResponse(
        long id,
        Instant createdAt,
        String status,
        List<Line> lines,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal shippingCost,
        BigDecimal total,
        AddressResponse shippingAddress,
        Payment payment) {

    /** One product line. {@code lineTotal} is unit price × quantity. */
    public record Line(long itemId, String name, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {

        static Line from(OrderItem i) {
            return new Line(i.itemId(), i.itemName(), i.unitPrice(), i.quantity(),
                    i.unitPrice().multiply(BigDecimal.valueOf(i.quantity())));
        }
    }

    /** The card used, safe parts only, and the payment service's approval reference. */
    public record Payment(String cardBrand, String last4, String reference) {
    }

    public static OrderResponse from(OrderDetails details) {
        Order o = details.order();
        return new OrderResponse(o.id(), o.createdAt(), o.status(),
                details.lines().stream().map(Line::from).toList(),
                o.subtotal(), o.tax(), o.shippingCost(), o.total(),
                AddressResponse.shippingOf(o),
                new Payment(o.cardBrand(), o.cardLast4(), o.paymentReference()));
    }
}
