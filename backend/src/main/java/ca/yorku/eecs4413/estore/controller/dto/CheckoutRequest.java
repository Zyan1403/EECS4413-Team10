package ca.yorku.eecs4413.estore.controller.dto;

import ca.yorku.eecs4413.estore.service.CheckoutDetails;
import jakarta.validation.Valid;

/**
 * Body of {@code POST /api/checkout}. Leave a field out (or null) to use the saved default
 * (C35); send it to use a temporary one for this order only (C36). The CVV is required for a
 * typed card. An empty body {@code {}} checks out with the saved address and card.
 */
public record CheckoutRequest(
        @Valid AddressInput shippingAddress,
        @Valid CardInput paymentMethod) {

    public CheckoutDetails toDetails() {
        return new CheckoutDetails(
                shippingAddress == null ? null : shippingAddress.toDetails(),
                paymentMethod == null ? null : paymentMethod.toDetails());
    }
}
