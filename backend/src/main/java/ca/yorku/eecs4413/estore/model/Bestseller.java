package ca.yorku.eecs4413.estore.model;

/**
 * A product for the shop floor's bestsellers shelf (bonus B07), with how many units of it have
 * been sold.
 *
 * @param unitsSold units in paid orders, all time; 0 for a product that is only there to fill the
 *                  shelf (shown as "Featured")
 */
public record Bestseller(Item item, int unitsSold) {
}
