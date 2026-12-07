package ca.yorku.eecs4413.estore.controller.dto;

import java.math.BigDecimal;

import ca.yorku.eecs4413.estore.controller.dto.ItemSummaryResponse.CategoryRef;
import ca.yorku.eecs4413.estore.model.Bestseller;
import ca.yorku.eecs4413.estore.model.Item;

/**
 * One product on the bestsellers shelf: the same fields as an ItemSummary, plus
 * {@code unitsSold} (0 for a product that is only featured, not a bestseller).
 */
public record BestsellerResponse(
        long id,
        String sku,
        String name,
        String brand,
        String model,
        CategoryRef category,
        BigDecimal price,
        int quantity,
        String imageUrl,
        int unitsSold) {

    public static BestsellerResponse from(Bestseller b) {
        Item i = b.item();
        return new BestsellerResponse(i.id(), i.sku(), i.name(), i.brand(), i.model(),
                CategoryRef.from(i.category()), i.price(), i.quantity(), i.imageUrl(), b.unitsSold());
    }
}
