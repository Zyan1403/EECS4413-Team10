package ca.yorku.eecs4413.estore.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ca.yorku.eecs4413.estore.config.JwtConfig;
import ca.yorku.eecs4413.estore.controller.security.SecurityConfig;
import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.BadRequestException;
import ca.yorku.eecs4413.estore.service.FieldProblem;
import ca.yorku.eecs4413.estore.service.NotFoundException;
import ca.yorku.eecs4413.estore.service.OrderDetails;
import ca.yorku.eecs4413.estore.service.PageResult;
import ca.yorku.eecs4413.estore.service.SalesHistoryService;
import ca.yorku.eecs4413.estore.service.SalesHistoryService.Sale;
import ca.yorku.eecs4413.estore.service.TokenService;

import jakarta.servlet.http.Cookie;

/** Tests /api/admin/orders at the HTTP level, with the service mocked and the real SecurityConfig. */
@WebMvcTest(AdminOrderController.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class AdminOrderControllerTest {

    private static final User ADMIN = new User(1L, "admin@example.com", "hash", "Store", "Admin", null, "ADMIN",
            null, null);
    private static final User SAM = new User(2L, "sam@example.com", "$2a$10$secret-hash", "Sam", "Lee",
            "416-555-0101", "CUSTOMER", Instant.parse("2026-10-01T12:00:00Z"), null);

    private static final Sale SALE;

    static {
        BigDecimal subtotal = new BigDecimal("100.00");
        BigDecimal tax = new BigDecimal("13.00");
        Order order = new Order(5L, 2L, "PAID", subtotal, tax, BigDecimal.ZERO, subtotal.add(tax),
                "Sam Lee", "12 Maple Ave", "Toronto", "ON", "Canada", "M4B 1B3", null,
                "VISA", "4242", "PAY-1", Instant.parse("2026-11-01T10:00:00Z"));
        OrderItem line = new OrderItem(1L, 5L, 9L, "Stratocaster", new BigDecimal("50.00"), 2);
        SALE = new Sale(new OrderDetails(order, List.of(line)), SAM);
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private SalesHistoryService salesHistoryService;

    private Cookie as(User user) {
        return new Cookie("AUTH_TOKEN", tokenService.issue(user));
    }

    // ---- access ----

    @Test
    void signedOutIs401() throws Exception {
        mvc.perform(get("/api/admin/orders")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/orders/5")).andExpect(status().isUnauthorized());
        verifyNoInteractions(salesHistoryService);
    }

    @Test
    void customerIs403() throws Exception {
        mvc.perform(get("/api/admin/orders").cookie(as(SAM))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/orders/5").cookie(as(SAM))).andExpect(status().isForbidden());
        verifyNoInteractions(salesHistoryService);
    }

    // ---- GET /api/admin/orders (A01-A04) ----

    @Test
    void searchPassesEveryFilterAndReturnsOrdersWithCustomer() throws Exception {
        LocalDate from = LocalDate.of(2026, 11, 1);
        LocalDate to = LocalDate.of(2026, 11, 30);
        when(salesHistoryService.salesHistory(2L, 9L, from, to, 1, 10))
                .thenReturn(new PageResult<>(List.of(SALE), 1, 10, 11));

        mvc.perform(get("/api/admin/orders").param("customerId", "2").param("itemId", "9")
                .param("from", "2026-11-01").param("to", "2026-11-30").param("page", "1").param("size", "10")
                .cookie(as(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(5))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-11-01T10:00:00Z"))
                .andExpect(jsonPath("$.content[0].status").value("PAID"))
                .andExpect(jsonPath("$.content[0].customer.id").value(2))
                .andExpect(jsonPath("$.content[0].customer.email").value("sam@example.com"))
                .andExpect(jsonPath("$.content[0].customer.firstName").value("Sam"))
                .andExpect(jsonPath("$.content[0].customer.lastName").value("Lee"))
                .andExpect(jsonPath("$.content[0].customer.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.content[0].lines[0].itemId").value(9))
                .andExpect(jsonPath("$.content[0].lines[0].name").value("Stratocaster"))
                .andExpect(jsonPath("$.content[0].lines[0].quantity").value(2))
                .andExpect(jsonPath("$.content[0].lines[0].lineTotal").value(100.00))
                .andExpect(jsonPath("$.content[0].total").value(113.00))
                .andExpect(jsonPath("$.content[0].payment.last4").value("4242"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(11))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void searchWithoutFiltersDefaultsToFirstPageOfTwenty() throws Exception {
        when(salesHistoryService.salesHistory(null, null, null, null, 0, 20))
                .thenReturn(new PageResult<>(List.of(), 0, 20, 0));

        mvc.perform(get("/api/admin/orders").cookie(as(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void badDateOrIdIs400() throws Exception {
        mvc.perform(get("/api/admin/orders").param("from", "2026-13-01").cookie(as(ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.message").value("Invalid value for 'from'"));
        mvc.perform(get("/api/admin/orders").param("to", "30/11/2026").cookie(as(ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("Invalid value for 'to'"));
        mvc.perform(get("/api/admin/orders").param("customerId", "sam").cookie(as(ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("Invalid value for 'customerId'"));
        verify(salesHistoryService, never()).salesHistory(any(), any(), any(), any(), anyInt(), anyInt());
    }

    @Test
    void fromAfterToIs400() throws Exception {
        when(salesHistoryService.salesHistory(null, null, LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 1), 0,
                20)).thenThrow(new BadRequestException("from: must be on or before 'to'",
                        List.of(new FieldProblem("from", "must be on or before 'to'"))));

        mvc.perform(get("/api/admin/orders").param("from", "2026-11-30").param("to", "2026-11-01")
                .cookie(as(ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details[0].field").value("from"));
    }

    // ---- GET /api/admin/orders/{id} (A05) ----

    @Test
    void getOrderShowsCustomerProductsPricesAndQuantities() throws Exception {
        when(salesHistoryService.order(5L)).thenReturn(SALE);

        mvc.perform(get("/api/admin/orders/5").cookie(as(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.customer.email").value("sam@example.com"))
                .andExpect(jsonPath("$.lines[0].name").value("Stratocaster"))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(50.00))
                .andExpect(jsonPath("$.lines[0].quantity").value(2))
                .andExpect(jsonPath("$.shippingAddress.city").value("Toronto"))
                .andExpect(jsonPath("$.subtotal").value(100.00))
                .andExpect(jsonPath("$.tax").value(13.00));
    }

    @Test
    void unknownOrderIs404() throws Exception {
        when(salesHistoryService.order(99L)).thenThrow(new NotFoundException("Order 99 not found"));

        mvc.perform(get("/api/admin/orders/99").cookie(as(ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.error.message").value("Order 99 not found"));
    }

    @Test
    void nonNumericOrderIdIs400() throws Exception {
        mvc.perform(get("/api/admin/orders/abc").cookie(as(ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
        verify(salesHistoryService, never()).order(anyLong());
    }
}
