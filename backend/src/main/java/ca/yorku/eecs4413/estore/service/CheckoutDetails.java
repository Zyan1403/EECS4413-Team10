package ca.yorku.eecs4413.estore.service;

/**
 * What the customer chose on the checkout page (C35, C36).
 *
 * @param shippingAddress a temporary address for this order only, or null to use the saved
 *                        default shipping address
 * @param card            a card typed in for this order only (CVV required), or null to use
 *                        the saved default card
 */
public record CheckoutDetails(AddressDetails shippingAddress, CardDetails card) {

    public static CheckoutDetails useSaved() {
        return new CheckoutDetails(null, null);
    }
}
