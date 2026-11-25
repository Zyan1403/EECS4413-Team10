package ca.yorku.eecs4413.estore.service;

import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.PaymentMethod;

/**
 * What the checkout page shows before "Confirm order": the cart, what it will cost, and the
 * saved address and card it can pre-load (C33, C34).
 *
 * @param savedShippingAddress null if the customer has none saved
 * @param savedCard            null if the customer has none saved
 */
public record CheckoutPreview(CartView cart, OrderTotals totals, Address savedShippingAddress,
        PaymentMethod savedCard) {
}
