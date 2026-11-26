package ca.yorku.eecs4413.estore.controller.dto;

import java.math.BigDecimal;

import ca.yorku.eecs4413.estore.model.NewItem;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/admin/items}. Sizes match the {@code items} columns. {@code model}
 * and {@code imageUrl} are optional; without an image URL the item uses {@code /images/<sku>.jpg}.
 */
public record NewItemRequest(
        @NotBlank @Size(max = 20) String sku,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 5000) String description,
        @NotNull Long categoryId,
        @NotBlank @Size(max = 60) String brand,
        @Size(max = 60) String model,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
        @NotNull @Min(0) Integer quantity,
        @Size(max = 255) String imageUrl) {

    public NewItem toNewItem() {
        return new NewItem(sku, name, description, categoryId, brand, model, price, quantity, imageUrl);
    }
}
