package ca.yorku.eecs4413.estore.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.BestsellerResponse;
import ca.yorku.eecs4413.estore.controller.dto.FacetsResponse;
import ca.yorku.eecs4413.estore.controller.dto.ItemResponse;
import ca.yorku.eecs4413.estore.controller.dto.ItemSummaryResponse;
import ca.yorku.eecs4413.estore.controller.dto.PageResponse;
import ca.yorku.eecs4413.estore.service.CatalogService;

/** Catalog endpoints. Public: they work with or without signing in. */
@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final CatalogService catalogService;

    public ItemController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    /**
     * {@code GET /api/items}: one page of the catalog (C09, C11–C17, C21). Every filter is
     * optional and they combine with AND, e.g.
     * {@code /api/items?category=guitars&brand=Fender&q=strat&sort=price_asc&page=0&size=20}.
     *
     * @param category a section's slug, e.g. {@code guitars} (the same slugs as the shop floor)
     * @param brand    exact brand, ignoring case
     * @param model    exact model, ignoring case
     * @param q        keywords, each looked for in the name, description, brand, model and category
     * @param sort     {@code name_asc} (default), {@code name_desc}, {@code price_asc} or
     *                 {@code price_desc}; anything else is 400
     */
    @GetMapping
    public PageResponse<ItemSummaryResponse> listItems(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) String model,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(catalogService.searchItems(category, brand, model, q, sort, page, size),
                ItemSummaryResponse::from);
    }

    /**
     * {@code GET /api/items/facets?category=guitars&brand=Fender}: the brands and models to offer
     * in the catalog's filter menus. Brands follow the category; models follow the category and
     * brand. Both parameters are optional.
     */
    @GetMapping("/facets")
    public FacetsResponse facets(@RequestParam(required = false) String category,
            @RequestParam(required = false) String brand) {
        return FacetsResponse.from(catalogService.facets(category, brand));
    }

    /**
     * {@code GET /api/items/bestsellers?limit=6}: the shop floor's bestsellers shelf (bonus B07).
     * Up to {@code limit} (1–12, default 6) in-stock products, most units sold in paid orders
     * first; products that never sold fill any places left, with {@code unitsSold: 0}.
     */
    @GetMapping("/bestsellers")
    public List<BestsellerResponse> bestsellers(@RequestParam(defaultValue = "6") int limit) {
        return catalogService.bestsellers(limit).stream().map(BestsellerResponse::from).toList();
    }

    /** {@code GET /api/items/{id}}: one product, including the quantity in stock (C18–C20). */
    @GetMapping("/{id}")
    public ItemResponse getItem(@PathVariable long id) {
        return ItemResponse.from(catalogService.getItem(id));
    }
}
