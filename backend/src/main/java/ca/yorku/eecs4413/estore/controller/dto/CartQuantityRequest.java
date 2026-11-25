package ca.yorku.eecs4413.estore.controller.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Body of {@code PUT /api/cart/items/{itemId}}. Use DELETE, not 0, to take a product out. */
public record CartQuantityRequest(
        @NotNull @Min(1) @Max(CartLimits.MAX_QUANTITY) Integer quantity) {
}
