package ca.yorku.eecs4413.estore.controller.dto;

import java.math.BigDecimal;
import java.util.List;

import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.service.CartLine;
import ca.yorku.eecs4413.estore.service.CartView;

/**
 * A cart as the cart page shows it, the same for guests and signed-in users. Prices and stock
 * are live, so {@code total} changes if a price does.
 *
 * @param itemCount units across all lines, for the cart badge
 * @param total     sum of the line totals, before tax and shipping
 */
public record CartResponse(List<Line> lines, int itemCount, BigDecimal total) {

    /**
     * One product line.
     *
     * @param available   units in stock right now
     * @param enoughStock false if {@code quantity} is more than {@code available}; checkout
     *                    will reject the cart until it is lowered
     * @param lineTotal   unitPrice × quantity
     */
    public record Line(long itemId, String sku, String name, String brand, String imageUrl,
            BigDecimal unitPrice, int quantity, int available, boolean enoughStock, BigDecimal lineTotal) {

        static Line from(CartLine line) {
            Item i = line.item();
            return new Line(i.id(), i.sku(), i.name(), i.brand(), i.imageUrl(), i.price(),
                    line.quantity(), i.quantity(), line.enoughStock(), line.lineTotal());
        }
    }

    public static CartResponse from(CartView cart) {
        return new CartResponse(cart.lines().stream().map(Line::from).toList(), cart.itemCount(), cart.total());
    }
}
