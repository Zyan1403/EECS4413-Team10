package ca.yorku.eecs4413.estore.controller.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/admin/items/{id}/stock}: how many units to add (positive) or remove
 * (negative), never 0, and an optional note for the inventory history.
 */
public record StockAdjustmentRequest(
        @NotNull Integer change,
        @Size(max = 255) String note) {
}
