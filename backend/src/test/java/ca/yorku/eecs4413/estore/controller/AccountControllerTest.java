package ca.yorku.eecs4413.estore.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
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
import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;
import ca.yorku.eecs4413.estore.model.PaymentMethod;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.Account;
import ca.yorku.eecs4413.estore.service.AccountService;
import ca.yorku.eecs4413.estore.service.AccountUpdate;
import ca.yorku.eecs4413.estore.service.AccountUpdate.CardAction;
import ca.yorku.eecs4413.estore.service.NotFoundException;
import ca.yorku.eecs4413.estore.service.OrderDetails;
import ca.yorku.eecs4413.estore.service.OrderService;
import ca.yorku.eecs4413.estore.service.PageResult;
import ca.yorku.eecs4413.estore.service.TokenService;

import jakarta.servlet.http.Cookie;

/**
 * Tests /api/account at the HTTP level (JSON shapes, validation, the three meanings of
 * {@code paymentMethod}, sign-in), with the services mocked and the real SecurityConfig.
 */
@WebMvcTest(AccountController.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class AccountControllerTest {

    private static final User SAM = new User(2L, "sam@example.com", "$2a$10$secret-hash", "Sam", "Lee",
            "416-555-0101", "CUSTOMER", null, null);
    private static final Address HOME = new Address(10L, 2L, "SHIPPING", "Sam Lee", "12 Maple Ave", "Toronto",
            "ON", "Canada", "M4B 1B3", null, true, null);
    private static final PaymentMethod CARD = new PaymentMethod(30L, 2L, "Sam Lee", "VISA", "4242", 8, 2029,
            "tok_secret", null, true, null);
    private static final Account ACCOUNT = new Account(SAM, HOME, null, CARD);

    private static final String ADDRESS = """
            { "street": "4700 Keele St", "city": "Toronto", "province": "ON", "postalCode": "M3J 1P3" }""";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private OrderService orderService;

    private Cookie signedIn() {
        return new Cookie("AUTH_TOKEN", tokenService.issue(SAM));
    }

    private ResultActions putAccount(String json) throws Exception {
        return mvc.perform(put("/api/account").cookie(signedIn()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    /** Sends a PUT and returns what the controller passed to the service. */
    private AccountUpdate sentUpdate(String json) throws Exception {
        when(accountService.updateAccount(eq(2L), any())).thenReturn(ACCOUNT);
        putAccount(json).andExpect(status().isOk());
        ArgumentCaptor<AccountUpdate> update = ArgumentCaptor.forClass(AccountUpdate.class);
        verify(accountService).updateAccount(eq(2L), update.capture());
        return update.getValue();
    }

    // ---- GET /api/account ----

    @Test
    void accountShowsDetailsDefaultsAndSafeCardOnly() throws Exception {
        when(accountService.getAccount(2L)).thenReturn(ACCOUNT);

        mvc.perform(get("/api/account").cookie(signedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("sam@example.com"))
                .andExpect(jsonPath("$.phone").value("416-555-0101"))
                .andExpect(jsonPath("$.shippingAddress.id").value(10))
                .andExpect(jsonPath("$.shippingAddress.postalCode").value("M4B 1B3"))
                .andExpect(jsonPath("$.billingAddress").doesNotExist())
                .andExpect(jsonPath("$.paymentMethod.last4").value("4242"))
                .andExpect(jsonPath("$.paymentMethod.expiry").value("08/29"))
                .andExpect(jsonPath("$.paymentMethod.token").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void accountSignedOutIs401() throws Exception {
        mvc.perform(get("/api/account"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    // ---- PUT /api/account ----

    @Test
    void cardLeftOutMeansKeep() throws Exception {
        AccountUpdate update = sentUpdate("""
                { "firstName": "Sam", "lastName": "Lee", "shippingAddress": %s }""".formatted(ADDRESS));

        assertThat(update.cardAction()).isEqualTo(CardAction.KEEP);
        assertThat(update.shippingAddress().street()).isEqualTo("4700 Keele St");
        assertThat(update.billingAddress()).isNull();
    }

    @Test
    void cardNullMeansRemove() throws Exception {
        AccountUpdate update = sentUpdate("""
                { "firstName": "Sam", "lastName": "Lee", "paymentMethod": null }""");

        assertThat(update.cardAction()).isEqualTo(CardAction.REMOVE);
        assertThat(update.card()).isNull();
    }

    @Test
    void cardSentMeansReplace() throws Exception {
        AccountUpdate update = sentUpdate("""
                { "firstName": "Sam", "lastName": "Lee",
                  "paymentMethod": { "cardHolder": "Sam Lee", "cardNumber": "5555 5555 5555 4444", "expiry": "12/30" } }""");

        assertThat(update.cardAction()).isEqualTo(CardAction.REPLACE);
        assertThat(update.card().cardNumber()).isEqualTo("5555 5555 5555 4444");
    }

    @Test
    void invalidNewCardIsRejectedBeforeTheService() throws Exception {
        putAccount("""
                { "firstName": "Sam", "lastName": "Lee",
                  "paymentMethod": { "cardHolder": "Sam Lee", "cardNumber": "1234", "expiry": "12/30" } }""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        verify(accountService, never()).updateAccount(anyLong(), any());
    }

    @Test
    void blankNameAndBadAddressAreRejected() throws Exception {
        putAccount("{ \"firstName\": \" \", \"lastName\": \"Lee\" }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("firstName: must not be blank"));
        putAccount("{ \"firstName\": \"Sam\", \"lastName\": \"Lee\", \"billingAddress\": { \"street\": \"1 A St\" } }")
                .andExpect(status().isBadRequest());
        verify(accountService, never()).updateAccount(anyLong(), any());
    }

    @Test
    void updateSignedOutIs401() throws Exception {
        mvc.perform(put("/api/account").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // ---- GET /api/account/orders ----

    private static OrderDetails sampleOrder() {
        Order order = new Order(1001L, 2L, "PAID", new BigDecimal("2199.98"), new BigDecimal("285.99"),
                new BigDecimal("0.00"), new BigDecimal("2485.97"), "Sam Lee", "12 Maple Ave", "Toronto", "ON",
                "Canada", "M4B 1B3", null, "VISA", "4242", "PAY-7F3A", Instant.parse("2026-12-01T18:22:05Z"));
        OrderItem line = new OrderItem(1L, 1001L, 1L, "Stratocaster", new BigDecimal("1099.99"), 2);
        return new OrderDetails(order, List.of(line));
    }

    @Test
    void ordersReturnsAPageInTheContractShape() throws Exception {
        when(orderService.purchaseHistory(2L, 0, 20)).thenReturn(new PageResult<>(List.of(sampleOrder()), 0, 20, 1));

        mvc.perform(get("/api/account/orders").cookie(signedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content[0].id").value(1001))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-12-01T18:22:05Z"))
                .andExpect(jsonPath("$.content[0].lines[0].name").value("Stratocaster"))
                .andExpect(jsonPath("$.content[0].lines[0].lineTotal").value(2199.98))
                .andExpect(jsonPath("$.content[0].total").value(2485.97))
                .andExpect(jsonPath("$.content[0].shippingAddress.city").value("Toronto"))
                .andExpect(jsonPath("$.content[0].payment.last4").value("4242"))
                .andExpect(jsonPath("$.content[0].payment.reference").value("PAY-7F3A"));
    }

    @Test
    void ordersPassesPagingParameters() throws Exception {
        when(orderService.purchaseHistory(2L, 3, 5)).thenReturn(new PageResult<>(List.of(), 3, 5, 0));

        mvc.perform(get("/api/account/orders?page=3&size=5").cookie(signedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void nonNumericPageIs400() throws Exception {
        mvc.perform(get("/api/account/orders?page=abc").cookie(signedIn()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    void oneOrderAndSomeoneElsesOrder() throws Exception {
        when(orderService.customerOrder(2L, 1001L)).thenReturn(sampleOrder());
        when(orderService.customerOrder(2L, 1002L)).thenThrow(new NotFoundException("Order 1002 not found"));

        mvc.perform(get("/api/account/orders/1001").cookie(signedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
        mvc.perform(get("/api/account/orders/1002").cookie(signedIn()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void ordersSignedOutIs401() throws Exception {
        mvc.perform(get("/api/account/orders")).andExpect(status().isUnauthorized());
    }
}
