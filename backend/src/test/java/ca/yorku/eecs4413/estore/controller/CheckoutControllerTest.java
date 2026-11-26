package ca.yorku.eecs4413.estore.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import ca.yorku.eecs4413.estore.config.JwtConfig;
import ca.yorku.eecs4413.estore.controller.security.SecurityConfig;
import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;
import ca.yorku.eecs4413.estore.model.PaymentMethod;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.CartLine;
import ca.yorku.eecs4413.estore.service.CartView;
import ca.yorku.eecs4413.estore.service.CheckoutDetails;
import ca.yorku.eecs4413.estore.service.CheckoutPreview;
import ca.yorku.eecs4413.estore.service.CheckoutService;
import ca.yorku.eecs4413.estore.service.CheckoutSignUpService;
import ca.yorku.eecs4413.estore.service.CheckoutSignUpService.CheckoutSignUp;
import ca.yorku.eecs4413.estore.service.ConflictException;
import ca.yorku.eecs4413.estore.service.GuestCartLine;
import ca.yorku.eecs4413.estore.service.NewCustomer;
import ca.yorku.eecs4413.estore.service.Session;
import ca.yorku.eecs4413.estore.service.OrderDetails;
import ca.yorku.eecs4413.estore.service.OrderTotals;
import ca.yorku.eecs4413.estore.service.OutOfStockException;
import ca.yorku.eecs4413.estore.service.PaymentDeniedException;
import ca.yorku.eecs4413.estore.service.PaymentUnavailableException;
import ca.yorku.eecs4413.estore.service.StockProblem;
import ca.yorku.eecs4413.estore.service.TokenService;

/** Tests /api/checkout at the HTTP level (JSON, status codes, sign-in), with the service mocked. */
@WebMvcTest(CheckoutController.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class CheckoutControllerTest {

    private static final User SAM = new User(2L, "sam@example.com", "$2a$10$secret-hash", "Sam", "Lee",
            "416-555-0101", "CUSTOMER", null, null);
    private static final Item GUITAR = new Item(1L, "GTR-001", "Stratocaster", "Solid-body electric guitar",
            new Category(1L, null, "Guitars", "guitars", 1), "Fender", "Player II", new BigDecimal("1099.99"), 4,
            "/images/GTR-001.jpg");
    private static final Order ORDER = new Order(50L, 2L, "PAID", new BigDecimal("1099.99"), new BigDecimal("143.00"),
            new BigDecimal("0.00"), new BigDecimal("1242.99"), "Sam Lee", "12 Maple Ave", "Toronto", "ON", "Canada",
            "M4B 1B3", null, "VISA", "4242", "PAY-1234ABCD", Instant.parse("2026-11-25T18:00:00Z"));
    private static final OrderDetails PLACED = new OrderDetails(ORDER,
            List.of(new OrderItem(1L, 50L, 1L, "Stratocaster", new BigDecimal("1099.99"), 1)));

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private CheckoutService checkoutService;

    @MockitoBean
    private CheckoutSignUpService checkoutSignUpService;

    // ---- POST /api/checkout/register (C31, C32) ----

    private static final User ADA = new User(7L, "ada@example.com", "$2a$10$secret-hash", "Ada", "Lovelace", null,
            "CUSTOMER", null, null);

    private static final String ADDRESS = """
            { "street": "4700 Keele St", "city": "Toronto", "province": "ON", "postalCode": "M3J 1P3" }""";

    private static String signUpJson(String shipping, String billing, String items) {
        return """
                { "firstName": "Ada", "lastName": "Lovelace", "email": "ada@example.com", "password": "correct horse",
                  "shippingAddress": %s, "billingAddress": %s, "items": %s }""".formatted(shipping, billing, items);
    }

    private ResultActions postSignUp(String json) throws Exception {
        return mvc.perform(post("/api/checkout/register").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void signUpSucceeds() {
        when(checkoutSignUpService.signUp(any(), any())).thenReturn(new CheckoutSignUp(
                new Session(ADA, "signed.jwt.token", Duration.ofHours(2)),
                new CartView(List.of(new CartLine(GUITAR, 2)))));
    }

    @Test
    void signUpWorksSignedOutAndReturns201WithCookieUserAndCart() throws Exception {
        signUpSucceeds();

        postSignUp(signUpJson(ADDRESS, ADDRESS, "[ { \"itemId\": 1, \"quantity\": 2 } ]"))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("AUTH_TOKEN=signed.jwt.token")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(jsonPath("$.user.id").value(7))
                .andExpect(jsonPath("$.user.email").value("ada@example.com"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.cart.lines[0].itemId").value(1))
                .andExpect(jsonPath("$.cart.lines[0].quantity").value(2))
                .andExpect(jsonPath("$.cart.itemCount").value(2));
    }

    @Test
    void signUpPassesBothAddressesAndTheGuestCartToTheService() throws Exception {
        signUpSucceeds();

        postSignUp(signUpJson(ADDRESS, ADDRESS.replace("4700 Keele St", "1 Yonge St"),
                "[ { \"itemId\": 1, \"quantity\": 2 }, { \"itemId\": 3, \"quantity\": 1 } ]"))
                .andExpect(status().isCreated());

        ArgumentCaptor<NewCustomer> customer = ArgumentCaptor.forClass(NewCustomer.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<GuestCartLine>> lines = ArgumentCaptor.forClass(List.class);
        verify(checkoutSignUpService).signUp(customer.capture(), lines.capture());
        assertThat(customer.getValue().email()).isEqualTo("ada@example.com");
        assertThat(customer.getValue().shippingAddress().street()).isEqualTo("4700 Keele St");
        assertThat(customer.getValue().billingAddress().street()).isEqualTo("1 Yonge St");
        assertThat(customer.getValue().paymentMethod()).isNull();
        assertThat(lines.getValue()).containsExactly(new GuestCartLine(1L, 2), new GuestCartLine(3L, 1));
    }

    @Test
    void signUpWithoutBillingAddressIs400() throws Exception {
        postSignUp(signUpJson(ADDRESS, "null", "[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details[0].field").value("billingAddress"));
        verify(checkoutSignUpService, never()).signUp(any(), any());
    }

    @Test
    void signUpWithoutShippingAddressIs400() throws Exception {
        postSignUp(signUpJson("null", ADDRESS, "[]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details[0].field").value("shippingAddress"));
        verify(checkoutSignUpService, never()).signUp(any(), any());
    }

    @Test
    void signUpWithoutItemsListOrWithBadLineIs400() throws Exception {
        postSignUp(signUpJson(ADDRESS, ADDRESS, "null")).andExpect(status().isBadRequest());
        postSignUp(signUpJson(ADDRESS, ADDRESS, "[ { \"itemId\": 1, \"quantity\": 0 } ]"))
                .andExpect(status().isBadRequest());
        postSignUp(signUpJson(ADDRESS, ADDRESS, "[ { \"itemId\": 1, \"quantity\": 100 } ]"))
                .andExpect(status().isBadRequest());
        verify(checkoutSignUpService, never()).signUp(any(), any());
    }

    @Test
    void signUpWithShortPasswordIs400() throws Exception {
        postSignUp(signUpJson(ADDRESS, ADDRESS, "[]").replace("correct horse", "short"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details[0].field").value("password"));
    }

    @Test
    void signUpWithTakenEmailIs409AndSetsNoCookie() throws Exception {
        when(checkoutSignUpService.signUp(any(), any()))
                .thenThrow(new ConflictException("EMAIL_TAKEN", "An account with this email already exists"));

        postSignUp(signUpJson(ADDRESS, ADDRESS, "[]"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("EMAIL_TAKEN"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    private ResultActions postCheckout(String json) throws Exception {
        return mvc.perform(post("/api/checkout").cookie(new jakarta.servlet.http.Cookie("AUTH_TOKEN", tokenService.issue(SAM)))
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private CheckoutDetails sentToService() {
        ArgumentCaptor<CheckoutDetails> details = ArgumentCaptor.forClass(CheckoutDetails.class);
        verify(checkoutService).checkout(eq(2L), details.capture());
        return details.getValue();
    }

    @Test
    void emptyBodyChecksOutWithSavedDetailsAndReturns201WithTheOrder() throws Exception {
        when(checkoutService.checkout(eq(2L), any())).thenReturn(PLACED);

        postCheckout("{}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(50))
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.lines[0].name").value("Stratocaster"))
                .andExpect(jsonPath("$.tax").value(143.00))
                .andExpect(jsonPath("$.total").value(1242.99))
                .andExpect(jsonPath("$.shippingAddress.street").value("12 Maple Ave"))
                .andExpect(jsonPath("$.payment.last4").value("4242"))
                .andExpect(jsonPath("$.payment.reference").value("PAY-1234ABCD"));

        assertThat(sentToService()).isEqualTo(CheckoutDetails.useSaved());
    }

    @Test
    void temporaryAddressAndCardArePassedThrough() throws Exception {
        when(checkoutService.checkout(eq(2L), any())).thenReturn(PLACED);

        postCheckout("""
                { "shippingAddress": { "street": "4700 Keele St", "city": "Toronto", "province": "ON", "postalCode": "M3J 1P3" },
                  "paymentMethod": { "cardHolder": "Sam Lee", "cardNumber": "4111 1111 1111 1111", "expiry": "03/28", "cvv": "123" } }""")
                .andExpect(status().isCreated());

        CheckoutDetails details = sentToService();
        assertThat(details.shippingAddress().street()).isEqualTo("4700 Keele St");
        assertThat(details.card().cardNumber()).isEqualTo("4111 1111 1111 1111");
        assertThat(details.card().cvv()).isEqualTo("123");
    }

    @Test
    void deniedPaymentIs402WithTheExactSpecMessage() throws Exception {
        when(checkoutService.checkout(eq(2L), any())).thenThrow(new PaymentDeniedException());

        postCheckout("{}")
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error.code").value("PAYMENT_DENIED"))
                .andExpect(jsonPath("$.error.message").value("Credit Card Authorization Failed."));
    }

    @Test
    void paymentServiceDownIs503() throws Exception {
        when(checkoutService.checkout(eq(2L), any())).thenThrow(new PaymentUnavailableException());

        postCheckout("{}")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error.code").value("PAYMENT_UNAVAILABLE"));
    }

    @Test
    void shortStockIs409WithDetails() throws Exception {
        when(checkoutService.checkout(eq(2L), any())).thenThrow(new OutOfStockException(
                List.of(new StockProblem(1L, "Stratocaster", 2, 1, false))));

        postCheckout("{}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.error.details[0].available").value(1));
    }

    @Test
    void emptyCartIs409() throws Exception {
        when(checkoutService.checkout(eq(2L), any())).thenThrow(new ConflictException("CART_EMPTY", "Your cart is empty"));

        postCheckout("{}").andExpect(status().isConflict()).andExpect(jsonPath("$.error.code").value("CART_EMPTY"));
    }

    @Test
    void malformedCardIs400BeforeTheService() throws Exception {
        postCheckout("""
                { "paymentMethod": { "cardHolder": "Sam Lee", "cardNumber": "4111", "expiry": "13/28", "cvv": "1" } }""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        verify(checkoutService, never()).checkout(anyLong(), any());
    }

    @Test
    void checkoutNeedsSignIn() throws Exception {
        mvc.perform(post("/api/checkout").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/checkout")).andExpect(status().isUnauthorized());
        verify(checkoutService, never()).checkout(anyLong(), any());
    }

    @Test
    void previewShowsTotalsAndSavedDetailsWithoutTheFullCardNumber() throws Exception {
        CartView cart = new CartView(List.of(new CartLine(GUITAR, 1)));
        Address home = new Address(10L, 2L, "SHIPPING", "Sam Lee", "12 Maple Ave", "Toronto", "ON", "Canada",
                "M4B 1B3", null, true, null);
        PaymentMethod card = new PaymentMethod(30L, 2L, "Sam Lee", "VISA", "4242", 8, 2029, "tok_secret", null, true, null);
        when(checkoutService.preview(2L)).thenReturn(
                new CheckoutPreview(cart, OrderTotals.of(cart.total()), home, card));

        mvc.perform(get("/api/checkout").cookie(new jakarta.servlet.http.Cookie("AUTH_TOKEN", tokenService.issue(SAM))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].name").value("Stratocaster"))
                .andExpect(jsonPath("$.subtotal").value(1099.99))
                .andExpect(jsonPath("$.tax").value(143.00))
                .andExpect(jsonPath("$.total").value(1242.99))
                .andExpect(jsonPath("$.shippingAddress.street").value("12 Maple Ave"))
                .andExpect(jsonPath("$.paymentMethod.last4").value("4242"))
                .andExpect(jsonPath("$.paymentMethod.expiry").value("08/29"))
                .andExpect(jsonPath("$.paymentMethod.token").doesNotExist());
    }
}
