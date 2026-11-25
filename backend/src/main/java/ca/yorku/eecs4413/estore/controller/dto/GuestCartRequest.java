package ca.yorku.eecs4413.estore.controller.dto;

import java.util.List;

import ca.yorku.eecs4413.estore.service.GuestCartLine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/cart/guest} and {@code POST /api/cart/merge}: the guest cart the
 * browser keeps in localStorage, e.g. {@code {"items": [{"itemId": 1, "quantity": 2}]}}.
 */
public record GuestCartRequest(
        @NotNull @Size(max = CartLimits.MAX_LINES) List<@NotNull @Valid Line> items) {

    public record Line(
            @NotNull @Positive Long itemId,
            @NotNull @Min(1) @Max(CartLimits.MAX_QUANTITY) Integer quantity) {
    }

    public List<GuestCartLine> toGuestLines() {
        return items.stream().map(l -> new GuestCartLine(l.itemId(), l.quantity())).toList();
    }
}
