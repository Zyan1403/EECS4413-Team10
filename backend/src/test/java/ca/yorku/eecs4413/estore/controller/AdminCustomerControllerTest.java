package ca.yorku.eecs4413.estore.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ca.yorku.eecs4413.estore.config.JwtConfig;
import ca.yorku.eecs4413.estore.controller.security.SecurityConfig;
import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.Account;
import ca.yorku.eecs4413.estore.service.BadRequestException;
import ca.yorku.eecs4413.estore.service.CustomerAdminService;
import ca.yorku.eecs4413.estore.service.FieldProblem;
import ca.yorku.eecs4413.estore.service.NotFoundException;
import ca.yorku.eecs4413.estore.service.OrderDetails;
import ca.yorku.eecs4413.estore.service.PageResult;
import ca.yorku.eecs4413.estore.service.TokenService;

import jakarta.servlet.http.Cookie;

/** Tests /api/admin/customers at the HTTP level, with the service mocked and the real SecurityConfig. */
@WebMvcTest(AdminCustomerController.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class AdminCustomerControllerTest {

    private static final User ADMIN = new User(1L, "admin@example.com", "hash", "Store", "Admin", null, "ADMIN",
            null, null);
    private static final User SAM = new User(2L, "sam@example.com", "$2a$10$secret-hash", "Sam", "Lee",
            "416-555-0101", "CUSTOMER", Instant.parse("2026-10-01T12:00:00Z"), null);
    private static final Account ACCOUNT = new Account(SAM, null, null, null);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private CustomerAdminService customerAdminService;

    private Cookie as(User user) {
        return new Cookie("AUTH_TOKEN", tokenService.issue(user));
    }

    // ---- access ----

    @Test
    void signedOutIs401() throws Exception {
        mvc.perform(get("/api/admin/customers")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerIs403() throws Exception {
        mvc.perform(get("/api/admin/customers").cookie(as(SAM))).andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/customers/2").cookie(as(SAM)).contentType(MediaType.APPLICATION_JSON)
                .content("{ \"firstName\": \"X\", \"lastName\": \"Y\" }")).andExpect(status().isForbidden());
        verify(customerAdminService, never()).updateCustomer(anyLong(), any(), any(), any());
    }

    // ---- GET /api/admin/customers ----

    @Test
    void searchReturnsPageWithoutPasswordHash() throws Exception {
        when(customerAdminService.searchCustomers("sam", 1, 10))
                .thenReturn(new PageResult<>(List.of(SAM), 1, 10, 11));

        mvc.perform(get("/api/admin/customers").param("q", "sam").param("page", "1").param("size", "10")
                .cookie(as(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(2))
                .andExpect(jsonPath("$.content[0].email").value("sam@example.com"))
                .andExpect(jsonPath("$.content[0].phone").value("416-555-0101"))
                .andExpect(jsonPath("$.content[0].role").value("CUSTOMER"))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-10-01T12:00:00Z"))
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(11))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void searchDefaultsToFirstPageOfTwenty() throws Exception {
        when(customerAdminService.searchCustomers(null, 0, 20)).thenReturn(new PageResult<>(List.of(), 0, 20, 0));

        mvc.perform(get("/api/admin/customers").cookie(as(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void badPagingIs400() throws Exception {
        when(customerAdminService.searchCustomers(null, -1, 20)).thenThrow(new BadRequestException(
                "page: must be 0 or more", List.of(new FieldProblem("page", "must be 0 or more"))));

        mvc.perform(get("/api/admin/customers").param("page", "-1").cookie(as(ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details[0].field").value("page"));
    }

    // ---- GET /api/admin/customers/{id} ----

    @Test
    void getCustomerShowsAccount() throws Exception {
        when(customerAdminService.getCustomer(2L)).thenReturn(ACCOUNT);

        mvc.perform(get("/api/admin/customers/2").cookie(as(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.firstName").value("Sam"))
                .andExpect(jsonPath("$.phone").value("416-555-0101"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void unknownCustomerIs404() throws Exception {
        when(customerAdminService.getCustomer(99L)).thenThrow(new NotFoundException("Customer 99 not found"));

        mvc.perform(get("/api/admin/customers/99").cookie(as(ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.error.message").value("Customer 99 not found"));
    }

    @Test
    void nonNumericIdIs400() throws Exception {
        mvc.perform(get("/api/admin/customers/abc").cookie(as(ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    // ---- PUT /api/admin/customers/{id} ----

    @Test
    void updatePassesNameAndPhone() throws Exception {
        when(customerAdminService.updateCustomer(2L, "Samantha", "Lee", "416-555-0199")).thenReturn(ACCOUNT);

        mvc.perform(put("/api/admin/customers/2").cookie(as(ADMIN)).contentType(MediaType.APPLICATION_JSON)
                .content("{ \"firstName\": \"Samantha\", \"lastName\": \"Lee\", \"phone\": \"416-555-0199\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
        verify(customerAdminService).updateCustomer(2L, "Samantha", "Lee", "416-555-0199");
    }

    @Test
    void updateWithMissingOrTooLongFieldsIs400() throws Exception {
        mvc.perform(put("/api/admin/customers/2").cookie(as(ADMIN)).contentType(MediaType.APPLICATION_JSON)
                .content("{ \"firstName\": \" \", \"lastName\": \"Lee\" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details[0].field").value("firstName"));
        mvc.perform(put("/api/admin/customers/2").cookie(as(ADMIN)).contentType(MediaType.APPLICATION_JSON)
                .content("{ \"firstName\": \"Sam\", \"lastName\": \"Lee\", \"phone\": \"%s\" }"
                        .formatted("1".repeat(21))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details[0].field").value("phone"));
        verify(customerAdminService, never()).updateCustomer(anyLong(), any(), any(), any());
    }

    @Test
    void updatingUnknownCustomerIs404() throws Exception {
        when(customerAdminService.updateCustomer(99L, "Sam", "Lee", null))
                .thenThrow(new NotFoundException("Customer 99 not found"));

        mvc.perform(put("/api/admin/customers/99").cookie(as(ADMIN)).contentType(MediaType.APPLICATION_JSON)
                .content("{ \"firstName\": \"Sam\", \"lastName\": \"Lee\" }"))
                .andExpect(status().isNotFound());
    }

    // ---- GET /api/admin/customers/{id}/orders ----

    @Test
    void purchaseHistoryReturnsOrderPage() throws Exception {
        BigDecimal subtotal = new BigDecimal("100.00");
        BigDecimal tax = new BigDecimal("13.00");
        Order order = new Order(5L, 2L, "PAID", subtotal, tax, BigDecimal.ZERO, subtotal.add(tax),
                "Sam Lee", "12 Maple Ave", "Toronto", "ON", "Canada", "M4B 1B3", null,
                "VISA", "4242", "PAY-1", Instant.parse("2026-11-01T10:00:00Z"));
        OrderItem line = new OrderItem(1L, 5L, 9L, "Stratocaster", new BigDecimal("50.00"), 2);
        when(customerAdminService.purchaseHistory(2L, 0, 20))
                .thenReturn(new PageResult<>(List.of(new OrderDetails(order, List.of(line))), 0, 20, 1));

        mvc.perform(get("/api/admin/customers/2/orders").cookie(as(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(5))
                .andExpect(jsonPath("$.content[0].lines[0].name").value("Stratocaster"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void purchaseHistoryOfUnknownCustomerIs404() throws Exception {
        when(customerAdminService.purchaseHistory(99L, 0, 20))
                .thenThrow(new NotFoundException("Customer 99 not found"));

        mvc.perform(get("/api/admin/customers/99/orders").cookie(as(ADMIN)))
                .andExpect(status().isNotFound());
    }
}
