package ca.yorku.eecs4413.estore.controller.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.SalesHistoryService.Sale;

/**
 * One order in the admin sales history (A01, A05): the same fields as {@link OrderResponse},
 * plus the customer who placed it. Never includes the customer's password hash.
 */
public record SaleResponse(
        long id,
        Instant createdAt,
        String status,
        Customer customer,
        List<OrderResponse.Line> lines,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal shippingCost,
        BigDecimal total,
        AddressResponse shippingAddress,
        OrderResponse.Payment payment) {

    /** Who placed the order. */
    public record Customer(long id, String email, String firstName, String lastName) {

        static Customer from(User u) {
            return u == null ? null : new Customer(u.id(), u.email(), u.firstName(), u.lastName());
        }
    }

    public static SaleResponse from(Sale sale) {
        OrderResponse o = OrderResponse.from(sale.details());
        return new SaleResponse(o.id(), o.createdAt(), o.status(), Customer.from(sale.customer()), o.lines(),
                o.subtotal(), o.tax(), o.shippingCost(), o.total(), o.shippingAddress(), o.payment());
    }
}
