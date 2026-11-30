package ca.yorku.eecs4413.estore.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.ItemResponse;
import ca.yorku.eecs4413.estore.controller.dto.NewItemRequest;
import ca.yorku.eecs4413.estore.controller.dto.PageResponse;
import ca.yorku.eecs4413.estore.controller.dto.StockAdjustmentRequest;
import ca.yorku.eecs4413.estore.controller.dto.StockChangeResponse;
import ca.yorku.eecs4413.estore.service.InventoryService;
import ca.yorku.eecs4413.estore.service.SignedInUser;
import jakarta.validation.Valid;

/**
 * Admin inventory (A10–A12). Admin only, like everything under {@code /api/admin}. Each stock
 * change is logged with the signed-in admin's id.
 */
@RestController
@RequestMapping("/api/admin/items")
public class AdminInventoryController {

    private final InventoryService inventoryService;

    public AdminInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    /** {@code POST /api/admin/items}: adds a product with its starting stock; 201 with the saved item (A12). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ItemResponse addItem(@AuthenticationPrincipal SignedInUser me, @Valid @RequestBody NewItemRequest request) {
        return ItemResponse.from(inventoryService.addItem(request.toNewItem(), me.id()));
    }

    /** {@code POST /api/admin/items/{id}/stock}: adds or removes units; returns the item with its new stock (A11). */
    @PostMapping("/{id}/stock")
    public ItemResponse adjustStock(@AuthenticationPrincipal SignedInUser me, @PathVariable long id,
            @Valid @RequestBody StockAdjustmentRequest request) {
        return ItemResponse.from(inventoryService.adjustStock(id, request.change(), request.note(), me.id()));
    }

    /** {@code GET /api/admin/items/{id}/stock-history?page=0&size=20}: every stock change, newest first (A10). */
    @GetMapping("/{id}/stock-history")
    public PageResponse<StockChangeResponse> stockHistory(@PathVariable long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(inventoryService.stockHistory(id, page, size), StockChangeResponse::from);
    }
}
