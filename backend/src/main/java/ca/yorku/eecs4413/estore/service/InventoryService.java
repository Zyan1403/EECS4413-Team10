package ca.yorku.eecs4413.estore.service;

import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.yorku.eecs4413.estore.dao.CategoryDao;
import ca.yorku.eecs4413.estore.dao.InventoryLogDao;
import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.InventoryLogEntry;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.NewItem;

/**
 * Admin inventory (A11, A12, T39): changing an item's stock and adding products. Every stock
 * change writes an {@code inventory_log} row in the same transaction, naming the admin.
 */
@Service
public class InventoryService {

    private final ItemDao itemDao;
    private final InventoryLogDao inventoryLogDao;
    private final CategoryDao categoryDao;

    public InventoryService(ItemDao itemDao, InventoryLogDao inventoryLogDao, CategoryDao categoryDao) {
        this.itemDao = itemDao;
        this.inventoryLogDao = inventoryLogDao;
        this.categoryDao = categoryDao;
    }

    /**
     * Adds stock ({@code change > 0}, logged as {@code RESTOCK}) or removes it ({@code change < 0},
     * logged as {@code ADJUSTMENT}). The change is applied with one guarded UPDATE, so it can't
     * race a checkout into negative stock. Works on hidden items too.
     *
     * @param note    optional reason shown in the inventory history; blank means none
     * @param adminId the signed-in admin, saved as {@code changed_by}
     * @return the item with its new stock level
     * @throws BadRequestException if {@code change} is 0 or would take the stock below 0
     * @throws NotFoundException   if there is no such item
     */
    @Transactional
    public Item adjustStock(long itemId, int change, String note, long adminId) {
        if (change == 0) {
            throw invalid("change", "must not be 0");
        }
        Integer after = itemDao.adjustQuantity(itemId, change).orElse(null);
        if (after == null) {
            Item item = itemDao.findById(itemId).orElseThrow(() -> itemNotFound(itemId));
            throw invalid("change", "would take the stock below 0 (" + item.quantity() + " in stock)");
        }
        inventoryLogDao.insert(new InventoryLogEntry(null, itemId, change, after,
                change > 0 ? "RESTOCK" : "ADJUSTMENT", null, adminId, AddressRules.blankToNull(note), null));
        return itemDao.findById(itemId).orElseThrow(() -> itemNotFound(itemId));
    }

    /**
     * Adds a product to the catalog. If it starts with stock, an {@code INITIAL} log row is
     * written in the same transaction. A starting stock of 0 is not a change, so it is not
     * logged (the database rejects a log row whose change is 0).
     *
     * @param item    text fields are trimmed; a blank model is saved as none, and a blank image
     *                URL becomes {@code /images/<sku>.jpg}, the seed data's convention
     * @param adminId the signed-in admin, saved as {@code changed_by}
     * @return the saved item
     * @throws BadRequestException if the category doesn't exist or the stock or price is negative
     * @throws ConflictException   SKU_TAKEN if another item has this SKU
     */
    @Transactional
    public Item addItem(NewItem item, long adminId) {
        if (item.quantity() < 0) {
            throw invalid("quantity", "must be 0 or more");
        }
        if (item.price() == null || item.price().signum() < 0) {
            throw invalid("price", "must be 0 or more");
        }
        if (categoryDao.findById(item.categoryId()).isEmpty()) {
            throw invalid("categoryId", "no category has id " + item.categoryId());
        }
        String sku = item.sku().trim();
        if (itemDao.findBySku(sku).isPresent()) {
            throw skuTaken(sku);
        }
        String imageUrl = AddressRules.blankToNull(item.imageUrl());
        NewItem clean = new NewItem(sku, item.name().trim(), item.description().trim(), item.categoryId(),
                item.brand().trim(), AddressRules.blankToNull(item.model()), item.price(), item.quantity(),
                imageUrl == null ? "/images/" + sku + ".jpg" : imageUrl);

        long id;
        try {
            id = itemDao.insert(clean);
        } catch (DuplicateKeyException e) {
            // Another admin added the same SKU between the check above and this insert.
            throw skuTaken(sku);
        }
        if (clean.quantity() > 0) {
            inventoryLogDao.insert(new InventoryLogEntry(null, id, clean.quantity(), clean.quantity(), "INITIAL",
                    null, adminId, null, null));
        }
        return itemDao.findById(id)
                .orElseThrow(() -> new IllegalStateException("Item " + id + " vanished after insert"));
    }

    private static NotFoundException itemNotFound(long itemId) {
        return new NotFoundException("Item " + itemId + " not found");
    }

    private static ConflictException skuTaken(String sku) {
        return new ConflictException("SKU_TAKEN", "An item with SKU " + sku + " already exists");
    }

    private static BadRequestException invalid(String field, String message) {
        return new BadRequestException(field + ": " + message, List.of(new FieldProblem(field, message)));
    }
}
