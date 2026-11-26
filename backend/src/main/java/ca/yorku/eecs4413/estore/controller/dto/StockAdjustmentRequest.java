package ca.yorku.eecs4413.estore.controller.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/admin/items/{id}/stock}: how many units to add (positive) or remove
 * (negative), never 0, and an optional note for the inventory history. The change is capped at
 * one million either way, so stock can never overflow the {@code items.quantity} INTEGER column.
 */
public record StockAdjustmentRequest(
        @NotNull @Min(-StockAdjustmentRequest.MAX_CHANGE) @Max(StockAdjustmentRequest.MAX_CHANGE) Integer change,
        @Size(max = 255) String note) {

    /** Largest number of units one request may add or remove. */
    public static final int MAX_CHANGE = 1_000_000;
}
