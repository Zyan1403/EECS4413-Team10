package ca.yorku.eecs4413.estore.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import ca.yorku.eecs4413.estore.config.JwtConfig;
import ca.yorku.eecs4413.estore.controller.security.SecurityConfig;
import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.InventoryLogEntry;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.NewItem;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.BadRequestException;
import ca.yorku.eecs4413.estore.service.ConflictException;
import ca.yorku.eecs4413.estore.service.InventoryService;
import ca.yorku.eecs4413.estore.service.NotFoundException;
import ca.yorku.eecs4413.estore.service.PageResult;
import ca.yorku.eecs4413.estore.service.StockChange;
import ca.yorku.eecs4413.estore.service.TokenService;

import jakarta.servlet.http.Cookie;

/** Tests /api/admin/items at the HTTP level, with the service mocked and the real SecurityConfig. */
@WebMvcTest(AdminInventoryController.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class AdminInventoryControllerTest {

    private static final User ADMIN = new User(1L, "admin@example.com", "hash", "Store", "Admin", null, "ADMIN",
            null, null);
    private static final User SAM = new User(2L, "sam@example.com", "hash", "Sam", "Lee", null, "CUSTOMER",
            null, null);
    private static final Category GUITARS = new Category(1L, null, "Guitars", "guitars", 1);
    private static final Item TELE = new Item(42L, "GTR-900", "Telecaster", "A new guitar", GUITARS, "Fender",
            null, new BigDecimal("1299.00"), 7, "/images/GTR-900.jpg");

    private static final String NEW_ITEM = """
            { "sku": "GTR-900", "name": "Telecaster", "description": "A new guitar", "categoryId": 1,
              "brand": "Fender", "price": 1299.00, "quantity": 7 }""";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private InventoryService inventoryService;

    private Cookie as(User user) {
        return new Cookie("AUTH_TOKEN", tokenService.issue(user));
    }

    private ResultActions postJson(String path, User user, String json) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(json);
        return mvc.perform(user == null ? request : request.cookie(as(user)));
    }

    // ---- access ----

    @Test
    void signedOutIs401AndCustomerIs403() throws Exception {
        postJson("/api/admin/items", null, NEW_ITEM).andExpect(status().isUnauthorized());
        postJson("/api/admin/items", SAM, NEW_ITEM).andExpect(status().isForbidden());
        postJson("/api/admin/items/42/stock", SAM, "{ \"change\": 5 }").andExpect(status().isForbidden());
        verify(inventoryService, never()).addItem(any(), anyLong());
        verify(inventoryService, never()).adjustStock(anyLong(), anyInt(), any(), anyLong());
    }

    // ---- POST /api/admin/items ----

    @Test
    void addItemIs201AndPassesAdminId() throws Exception {
        when(inventoryService.addItem(any(), eq(1L))).thenReturn(TELE);

        postJson("/api/admin/items", ADMIN, NEW_ITEM)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.description").value("A new guitar"))
                .andExpect(jsonPath("$.quantity").value(7))
                .andExpect(jsonPath("$.category.name").value("Guitars"));

        ArgumentCaptor<NewItem> sent = ArgumentCaptor.forClass(NewItem.class);
        verify(inventoryService).addItem(sent.capture(), eq(1L));
        assertThat(sent.getValue()).isEqualTo(new NewItem("GTR-900", "Telecaster", "A new guitar", 1L, "Fender",
                null, new BigDecimal("1299.00"), 7, null));
    }

    @Test
    void addItemWithMissingFieldsIs400() throws Exception {
        postJson("/api/admin/items", ADMIN, "{ \"sku\": \"GTR-900\", \"name\": \"Telecaster\" }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details.length()").value(5));
        verify(inventoryService, never()).addItem(any(), anyLong());
    }

    @Test
    void addItemWithNegativeStockOrPriceIs400() throws Exception {
        postJson("/api/admin/items", ADMIN, NEW_ITEM.replace("\"quantity\": 7", "\"quantity\": -1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details[0].field").value("quantity"));
        postJson("/api/admin/items", ADMIN, NEW_ITEM.replace("1299.00", "-5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details[0].field").value("price"));
        postJson("/api/admin/items", ADMIN, NEW_ITEM.replace("1299.00", "12.345"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details[0].field").value("price"));
        verify(inventoryService, never()).addItem(any(), anyLong());
    }

    @Test
    void addItemWithTakenSkuIs409() throws Exception {
        when(inventoryService.addItem(any(), eq(1L)))
                .thenThrow(new ConflictException("SKU_TAKEN", "An item with SKU GTR-900 already exists"));

        postJson("/api/admin/items", ADMIN, NEW_ITEM)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("SKU_TAKEN"));
    }

    // ---- POST /api/admin/items/{id}/stock ----

    @Test
    void adjustStockPassesChangeNoteAndAdminId() throws Exception {
        when(inventoryService.adjustStock(42L, -2, "damaged", 1L)).thenReturn(TELE);

        postJson("/api/admin/items/42/stock", ADMIN, "{ \"change\": -2, \"note\": \"damaged\" }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.quantity").value(7));
        verify(inventoryService).adjustStock(42L, -2, "damaged", 1L);
    }

    @Test
    void adjustStockWithoutChangeIs400() throws Exception {
        postJson("/api/admin/items/42/stock", ADMIN, "{ }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details[0].field").value("change"));
        verify(inventoryService, never()).adjustStock(anyLong(), anyInt(), any(), anyLong());
    }

    /** A change this large would overflow the INTEGER stock column and come back as a 500. */
    @Test
    void adjustStockOverOneMillionIs400() throws Exception {
        for (String change : new String[] { "1000001", "-1000001", "2147483647", "-2147483648" }) {
            postJson("/api/admin/items/42/stock", ADMIN, "{ \"change\": " + change + " }")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                    .andExpect(jsonPath("$.error.details[0].field").value("change"));
        }
        verify(inventoryService, never()).adjustStock(anyLong(), anyInt(), any(), anyLong());
    }

    @Test
    void adjustStockAtTheLimitIsAccepted() throws Exception {
        when(inventoryService.adjustStock(anyLong(), anyInt(), any(), anyLong())).thenReturn(TELE);
        postJson("/api/admin/items/42/stock", ADMIN, "{ \"change\": 1000000 }").andExpect(status().isOk());
        verify(inventoryService).adjustStock(42L, 1_000_000, null, 1L);
    }

    @Test
    void adjustStockBelowZeroIs400() throws Exception {
        when(inventoryService.adjustStock(42L, -100, null, 1L))
                .thenThrow(new BadRequestException("change: would take the stock below 0 (7 in stock)"));

        postJson("/api/admin/items/42/stock", ADMIN, "{ \"change\": -100 }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("change: would take the stock below 0 (7 in stock)"));
    }

    @Test
    void adjustingUnknownItemIs404() throws Exception {
        when(inventoryService.adjustStock(99L, 5, null, 1L)).thenThrow(new NotFoundException("Item 99 not found"));

        postJson("/api/admin/items/99/stock", ADMIN, "{ \"change\": 5 }")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    // ---- GET /api/admin/items/{id}/stock-history ----

    @Test
    void stockHistoryReturnsPagedEntriesWithAdmin() throws Exception {
        StockChange sale = new StockChange(new InventoryLogEntry(11L, 42L, -2, 5, "SALE", 50L, null, null,
                Instant.parse("2026-11-20T15:00:00Z")), null);
        StockChange restock = new StockChange(new InventoryLogEntry(10L, 42L, 4, 7, "RESTOCK", null, 1L,
                "delivery", Instant.parse("2026-11-19T09:30:00Z")), ADMIN);
        when(inventoryService.stockHistory(42L, 1, 2)).thenReturn(new PageResult<>(List.of(sale, restock), 1, 2, 5));

        mvc.perform(get("/api/admin/items/42/stock-history").param("page", "1").param("size", "2")
                .cookie(as(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(11))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-11-20T15:00:00Z"))
                .andExpect(jsonPath("$.content[0].change").value(-2))
                .andExpect(jsonPath("$.content[0].quantityAfter").value(5))
                .andExpect(jsonPath("$.content[0].reason").value("SALE"))
                .andExpect(jsonPath("$.content[0].orderId").value(50))
                .andExpect(jsonPath("$.content[0].changedBy").isEmpty())
                .andExpect(jsonPath("$.content[1].reason").value("RESTOCK"))
                .andExpect(jsonPath("$.content[1].orderId").isEmpty())
                .andExpect(jsonPath("$.content[1].changedBy.id").value(1))
                .andExpect(jsonPath("$.content[1].changedBy.firstName").value("Store"))
                .andExpect(jsonPath("$.content[1].changedBy.email").value("admin@example.com"))
                .andExpect(jsonPath("$.content[1].changedBy.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.content[1].note").value("delivery"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void stockHistoryDefaultsToFirstPageOfTwenty() throws Exception {
        when(inventoryService.stockHistory(42L, 0, 20)).thenReturn(new PageResult<>(List.of(), 0, 20, 0));

        mvc.perform(get("/api/admin/items/42/stock-history").cookie(as(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void stockHistoryOfUnknownItemIs404() throws Exception {
        when(inventoryService.stockHistory(99L, 0, 20)).thenThrow(new NotFoundException("Item 99 not found"));

        mvc.perform(get("/api/admin/items/99/stock-history").cookie(as(ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void stockHistoryIsAdminOnly() throws Exception {
        mvc.perform(get("/api/admin/items/42/stock-history")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/items/42/stock-history").cookie(as(SAM))).andExpect(status().isForbidden());
        verify(inventoryService, never()).stockHistory(anyLong(), anyInt(), anyInt());
    }
}
