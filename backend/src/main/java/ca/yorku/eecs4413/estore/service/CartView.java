package ca.yorku.eecs4413.estore.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * A cart priced from the live catalog, for a signed-in user or a guest. Products that have been
 * hidden or deleted are left out, so they never count towards the total.
 */
public record CartView(List<CartLine> lines) {

    public CartView {
        lines = List.copyOf(lines);
    }

    /** Sum of the line totals, before tax and shipping. */
    public BigDecimal total() {
        return lines.stream()
                .map(CartLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Number of units across all lines, e.g. for the cart badge. */
    public int itemCount() {
        return lines.stream().mapToInt(CartLine::quantity).sum();
    }
}
