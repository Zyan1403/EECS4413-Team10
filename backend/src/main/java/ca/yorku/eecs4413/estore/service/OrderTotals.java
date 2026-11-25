package ca.yorku.eecs4413.estore.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * What an order costs: 13% Ontario HST on the subtotal, rounded to the cent, and free shipping.
 * {@code total} always equals subtotal + tax + shipping, which the database also checks.
 */
public record OrderTotals(BigDecimal subtotal, BigDecimal tax, BigDecimal shippingCost, BigDecimal total) {

    static final BigDecimal TAX_RATE = new BigDecimal("0.13");
    static final BigDecimal SHIPPING_COST = new BigDecimal("0.00");

    public static OrderTotals of(BigDecimal subtotal) {
        BigDecimal sub = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal tax = sub.multiply(TAX_RATE).setScale(2, RoundingMode.HALF_UP);
        return new OrderTotals(sub, tax, SHIPPING_COST, sub.add(tax).add(SHIPPING_COST));
    }
}
