package ca.yorku.eecs4413.estore.controller.dto;

import java.math.BigDecimal;
import java.util.List;

import ca.yorku.eecs4413.estore.service.CheckoutPreview;
import ca.yorku.eecs4413.estore.service.OrderTotals;

/**
 * What the checkout page shows before "Confirm order": the cart lines, the cost with tax, and
 * the saved address and card to pre-load (null if none is saved). The card is shown without
 * its full number.
 */
public record CheckoutPreviewResponse(
        List<CartResponse.Line> lines,
        int itemCount,
        BigDecimal subtotal,
        BigDecimal tax,
        BigDecimal shippingCost,
        BigDecimal total,
        AddressResponse shippingAddress,
        CardResponse paymentMethod) {

    public static CheckoutPreviewResponse from(CheckoutPreview p) {
        OrderTotals t = p.totals();
        return new CheckoutPreviewResponse(
                p.cart().lines().stream().map(CartResponse.Line::from).toList(),
                p.cart().itemCount(), t.subtotal(), t.tax(), t.shippingCost(), t.total(),
                AddressResponse.from(p.savedShippingAddress()),
                CardResponse.from(p.savedCard()));
    }
}
