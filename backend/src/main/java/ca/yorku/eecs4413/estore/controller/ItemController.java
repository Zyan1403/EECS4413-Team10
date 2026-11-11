package ca.yorku.eecs4413.estore.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.service.CatalogService;

/** Catalog endpoints. Works with or without signing in. */
@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final CatalogService catalogService;

    public ItemController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    /** {@code GET /api/items}: every item in the catalog. */
    @GetMapping
    public List<Item> listItems() {
        return catalogService.listItems();
    }

    /** {@code GET /api/items/{id}}: one product, including the quantity in stock. */
    @GetMapping("/{id}")
    public Item getItem(@PathVariable long id) {
        return catalogService.getItem(id);
    }
}
