package ca.yorku.eecs4413.estore.controller.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Body of {@code POST /api/cart/items}. {@code quantity} is added to any already in the cart. */
public record AddToCartRequest(
        @NotNull @Positive Long itemId,
        @NotNull @Min(1) @Max(CartLimits.MAX_QUANTITY) Integer quantity) {
}
