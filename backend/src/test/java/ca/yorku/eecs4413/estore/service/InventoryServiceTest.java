package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.dao.DuplicateKeyException;

import ca.yorku.eecs4413.estore.dao.CategoryDao;
import ca.yorku.eecs4413.estore.dao.InventoryLogDao;
import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.InventoryLogEntry;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.NewItem;

/** Admin stock changes and new products, with the DAOs mocked. */
class InventoryServiceTest {

    private static final long ADMIN_ID = 1L;
    private static final Category GUITARS = new Category(1L, null, "Guitars", "guitars", 1);

    private ItemDao itemDao;
    private InventoryLogDao inventoryLogDao;
    private CategoryDao categoryDao;
    private InventoryService service;

    private static Item item(long id, int quantity) {
        return new Item(id, "GTR-001", "Stratocaster", "A guitar", GUITARS, "Fender", "Strat",
                new BigDecimal("999.99"), quantity, "/images/GTR-001.jpg");
    }

    /** Untrimmed on purpose, to check the service trims. */
    private static NewItem newItem(int quantity, String model, String imageUrl) {
        return new NewItem(" GTR-900 ", " Telecaster ", " A new guitar ", 1L, " Fender ", model,
                new BigDecimal("1299.00"), quantity, imageUrl);
    }

    @BeforeEach
    void setUp() {
        itemDao = mock(ItemDao.class);
        inventoryLogDao = mock(InventoryLogDao.class);
        categoryDao = mock(CategoryDao.class);
        service = new InventoryService(itemDao, inventoryLogDao, categoryDao);
    }

    private InventoryLogEntry loggedEntry() {
        ArgumentCaptor<InventoryLogEntry> entry = ArgumentCaptor.forClass(InventoryLogEntry.class);
        verify(inventoryLogDao).insert(entry.capture());
        return entry.getValue();
    }

    private void categoryExists() {
        when(categoryDao.findById(1L)).thenReturn(Optional.of(GUITARS));
    }

    // ---- adjustStock ----

    @Test
    void restockAddsUnitsThenLogsWithAdmin() {
        when(itemDao.adjustQuantity(5L, 10)).thenReturn(Optional.of(13));
        when(itemDao.findById(5L)).thenReturn(Optional.of(item(5L, 13)));

        Item result = service.adjustStock(5L, 10, " delivery ", ADMIN_ID);

        assertThat(result.quantity()).isEqualTo(13);
        InOrder order = inOrder(itemDao, inventoryLogDao);
        order.verify(itemDao).adjustQuantity(5L, 10);
        order.verify(inventoryLogDao).insert(any());
        InventoryLogEntry entry = loggedEntry();
        assertThat(entry.itemId()).isEqualTo(5L);
        assertThat(entry.change()).isEqualTo(10);
        assertThat(entry.quantityAfter()).isEqualTo(13);
        assertThat(entry.reason()).isEqualTo("RESTOCK");
        assertThat(entry.changedBy()).isEqualTo(ADMIN_ID);
        assertThat(entry.orderId()).isNull();
        assertThat(entry.note()).isEqualTo("delivery");
    }

    @Test
    void removingUnitsIsLoggedAsAdjustment() {
        when(itemDao.adjustQuantity(5L, -2)).thenReturn(Optional.of(1));
        when(itemDao.findById(5L)).thenReturn(Optional.of(item(5L, 1)));

        service.adjustStock(5L, -2, "  ", ADMIN_ID);

        InventoryLogEntry entry = loggedEntry();
        assertThat(entry.reason()).isEqualTo("ADJUSTMENT");
        assertThat(entry.change()).isEqualTo(-2);
        assertThat(entry.quantityAfter()).isEqualTo(1);
        assertThat(entry.note()).isNull();
    }

    @Test
    void stockCannotGoBelowZero() {
        when(itemDao.adjustQuantity(5L, -4)).thenReturn(Optional.empty());
        when(itemDao.findById(5L)).thenReturn(Optional.of(item(5L, 3)));

        assertThatThrownBy(() -> service.adjustStock(5L, -4, null, ADMIN_ID))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("change: would take the stock below 0 (3 in stock)");
        verify(inventoryLogDao, never()).insert(any());
    }

    @Test
    void adjustingUnknownItemIs404() {
        when(itemDao.adjustQuantity(99L, 5)).thenReturn(Optional.empty());
        when(itemDao.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.adjustStock(99L, 5, null, ADMIN_ID))
                .isInstanceOf(NotFoundException.class).hasMessage("Item 99 not found");
        verify(inventoryLogDao, never()).insert(any());
    }

    @Test
    void zeroChangeIsRejected() {
        assertThatThrownBy(() -> service.adjustStock(5L, 0, null, ADMIN_ID))
                .isInstanceOf(BadRequestException.class).hasMessage("change: must not be 0");
        verify(itemDao, never()).adjustQuantity(anyLong(), anyInt());
    }

    // ---- addItem ----

    @Test
    void addItemSavesTrimmedItemAndLogsInitialStock() {
        categoryExists();
        when(itemDao.findBySku("GTR-900")).thenReturn(Optional.empty());
        when(itemDao.insert(any())).thenReturn(42L);
        Item saved = item(42L, 7);
        when(itemDao.findById(42L)).thenReturn(Optional.of(saved));

        assertThat(service.addItem(newItem(7, " ", null), ADMIN_ID)).isEqualTo(saved);

        ArgumentCaptor<NewItem> inserted = ArgumentCaptor.forClass(NewItem.class);
        verify(itemDao).insert(inserted.capture());
        assertThat(inserted.getValue()).isEqualTo(new NewItem("GTR-900", "Telecaster", "A new guitar", 1L,
                "Fender", null, new BigDecimal("1299.00"), 7, "/images/GTR-900.jpg"));
        InventoryLogEntry entry = loggedEntry();
        assertThat(entry.itemId()).isEqualTo(42L);
        assertThat(entry.change()).isEqualTo(7);
        assertThat(entry.quantityAfter()).isEqualTo(7);
        assertThat(entry.reason()).isEqualTo("INITIAL");
        assertThat(entry.changedBy()).isEqualTo(ADMIN_ID);
    }

    @Test
    void addItemKeepsGivenImageAndModel() {
        categoryExists();
        when(itemDao.insert(any())).thenReturn(42L);
        when(itemDao.findById(42L)).thenReturn(Optional.of(item(42L, 1)));

        service.addItem(newItem(1, " Tele ", "/images/custom.png"), ADMIN_ID);

        ArgumentCaptor<NewItem> inserted = ArgumentCaptor.forClass(NewItem.class);
        verify(itemDao).insert(inserted.capture());
        assertThat(inserted.getValue().model()).isEqualTo("Tele");
        assertThat(inserted.getValue().imageUrl()).isEqualTo("/images/custom.png");
    }

    @Test
    void addItemWithNoStockWritesNoLogRow() {
        categoryExists();
        when(itemDao.insert(any())).thenReturn(42L);
        when(itemDao.findById(42L)).thenReturn(Optional.of(item(42L, 0)));

        service.addItem(newItem(0, null, null), ADMIN_ID);

        verify(inventoryLogDao, never()).insert(any());
    }

    @Test
    void negativeStockOrPriceIsRejected() {
        assertThatThrownBy(() -> service.addItem(newItem(-1, null, null), ADMIN_ID))
                .isInstanceOf(BadRequestException.class).hasMessage("quantity: must be 0 or more");
        NewItem negativePrice = new NewItem("X-1", "X", "X", 1L, "X", null, new BigDecimal("-0.01"), 1, null);
        assertThatThrownBy(() -> service.addItem(negativePrice, ADMIN_ID))
                .isInstanceOf(BadRequestException.class).hasMessage("price: must be 0 or more");
        NewItem noPrice = new NewItem("X-1", "X", "X", 1L, "X", null, null, 1, null);
        assertThatThrownBy(() -> service.addItem(noPrice, ADMIN_ID))
                .isInstanceOf(BadRequestException.class).hasMessage("price: must be 0 or more");
        verify(itemDao, never()).insert(any());
    }

    @Test
    void freeItemIsAllowed() {
        categoryExists();
        NewItem free = new NewItem("FREE-1", "Sticker", "A free sticker", 1L, "Zyan", null, BigDecimal.ZERO, 0, null);
        when(itemDao.insert(any())).thenReturn(40L);
        when(itemDao.findById(40L)).thenReturn(Optional.of(item(40L, 0)));

        service.addItem(free, ADMIN_ID);

        verify(itemDao).insert(any());
    }

    @Test
    void unknownCategoryIsRejected() {
        when(categoryDao.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addItem(newItem(1, null, null), ADMIN_ID))
                .isInstanceOf(BadRequestException.class).hasMessage("categoryId: no category has id 1");
        verify(itemDao, never()).insert(any());
    }

    @Test
    void takenSkuIs409() {
        categoryExists();
        when(itemDao.findBySku("GTR-900")).thenReturn(Optional.of(item(3L, 1)));

        assertThatThrownBy(() -> service.addItem(newItem(1, null, null), ADMIN_ID))
                .isInstanceOfSatisfying(ConflictException.class, e -> assertThat(e.code()).isEqualTo("SKU_TAKEN"));
        verify(itemDao, never()).insert(any());
    }

    @Test
    void skuTakenByARacingInsertIs409() {
        categoryExists();
        when(itemDao.findBySku("GTR-900")).thenReturn(Optional.empty());
        when(itemDao.insert(any())).thenThrow(new DuplicateKeyException("items_sku_key"));

        assertThatThrownBy(() -> service.addItem(newItem(1, null, null), ADMIN_ID))
                .isInstanceOf(ConflictException.class);
        verify(inventoryLogDao, never()).insert(any());
    }
}
