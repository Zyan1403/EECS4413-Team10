package ca.yorku.eecs4413.estore.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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
import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.CartLine;
import ca.yorku.eecs4413.estore.service.CartService;
import ca.yorku.eecs4413.estore.service.CartView;
import ca.yorku.eecs4413.estore.service.ConflictException;
import ca.yorku.eecs4413.estore.service.GuestCartLine;
import ca.yorku.eecs4413.estore.service.NotFoundException;
import ca.yorku.eecs4413.estore.service.OutOfStockException;
import ca.yorku.eecs4413.estore.service.StockProblem;
import ca.yorku.eecs4413.estore.service.TokenService;

import jakarta.servlet.http.Cookie;

/** Tests /api/cart at the HTTP level (JSON shape, validation, sign-in), with the service mocked. */
@WebMvcTest(CartController.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class CartControllerTest {

    private static final User SAM = new User(2L, "sam@example.com", "$2a$10$secret-hash", "Sam", "Lee",
            "416-555-0101", "CUSTOMER", null, null);

    private static final Item GUITAR = new Item(1L, "GTR-001", "Stratocaster", "Solid-body electric guitar",
            new Category(1L, null, "Guitars", "guitars", 1), "Fender", "Player II", new BigDecimal("1099.99"), 4, "/images/GTR-001.png");

    private static final CartView TWO_GUITARS = new CartView(List.of(new CartLine(GUITAR, 2)));

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TokenService tokenService;

    @MockitoBean
    private CartService cartService;

    private Cookie signedIn() {
        return new Cookie("AUTH_TOKEN", tokenService.issue(SAM));
    }

    @Test
    void getCartReturnsLinesWithLiveTotal() throws Exception {
        when(cartService.getCart(2L)).thenReturn(TWO_GUITARS);

        mvc.perform(get("/api/cart").cookie(signedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].itemId").value(1))
                .andExpect(jsonPath("$.lines[0].name").value("Stratocaster"))
                .andExpect(jsonPath("$.lines[0].unitPrice").value(1099.99))
                .andExpect(jsonPath("$.lines[0].quantity").value(2))
                .andExpect(jsonPath("$.lines[0].available").value(4))
                .andExpect(jsonPath("$.lines[0].enoughStock").value(true))
                .andExpect(jsonPath("$.lines[0].lineTotal").value(2199.98))
                .andExpect(jsonPath("$.itemCount").value(2))
                .andExpect(jsonPath("$.total").value(2199.98));
    }

    @Test
    void savedCartNeedsSignIn() throws Exception {
        mvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        mvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\": 1, \"quantity\": 1}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(cartService);
    }

    @Test
    void addItemPassesTheSignedInUser() throws Exception {
        when(cartService.addItem(2L, 1L, 2)).thenReturn(TWO_GUITARS);

        mvc.perform(post("/api/cart/items").cookie(signedIn()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\": 1, \"quantity\": 2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemCount").value(2));
    }

    @Test
    void addItemRejectsZeroOrMissingQuantity() throws Exception {
        mvc.perform(post("/api/cart/items").cookie(signedIn()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\": 1, \"quantity\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        mvc.perform(post("/api/cart/items").cookie(signedIn()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\": 1}"))
                .andExpect(status().isBadRequest());
        verify(cartService, never()).addItem(anyLong(), anyLong(), anyInt());
    }

    @Test
    void addingMoreThanStockIs409() throws Exception {
        when(cartService.addItem(2L, 1L, 5))
                .thenThrow(new OutOfStockException(List.of(new StockProblem(1L, "Stratocaster", 5, 4, false))));

        mvc.perform(post("/api/cart/items").cookie(signedIn()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\": 1, \"quantity\": 5}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.error.message").value("Only 4 of Stratocaster left in stock"));
    }

    @Test
    void changeQuantitySetsIt() throws Exception {
        when(cartService.changeQuantity(2L, 1L, 2)).thenReturn(TWO_GUITARS);

        mvc.perform(put("/api/cart/items/1").cookie(signedIn()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\": 2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines[0].quantity").value(2));
    }

    @Test
    void changeQuantityOfProductNotInCartIs404() throws Exception {
        when(cartService.changeQuantity(2L, 7L, 1)).thenThrow(new NotFoundException("Item 7 is not in your cart"));

        mvc.perform(put("/api/cart/items/7").cookie(signedIn()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\": 1}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void removeItemReturnsTheCartLeft() throws Exception {
        when(cartService.removeItem(2L, 1L)).thenReturn(new CartView(List.of()));

        mvc.perform(delete("/api/cart/items/1").cookie(signedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines").isEmpty())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void guestCartIsPricedWithoutSigningIn() throws Exception {
        when(cartService.priceGuestCart(List.of(new GuestCartLine(1L, 2)))).thenReturn(TWO_GUITARS);

        mvc.perform(post("/api/cart/guest").contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\": [{\"itemId\": 1, \"quantity\": 2}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2199.98));
    }

    @Test
    void guestCartRejectsBadLines() throws Exception {
        mvc.perform(post("/api/cart/guest").contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\": [{\"itemId\": 1, \"quantity\": -3}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        mvc.perform(post("/api/cart/guest").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verify(cartService, never()).priceGuestCart(any());
    }

    @Test
    void mergeNeedsSignInAndPassesTheGuestLines() throws Exception {
        String body = "{\"items\": [{\"itemId\": 1, \"quantity\": 2}]}";
        mvc.perform(post("/api/cart/merge").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        when(cartService.mergeGuestCart(eq(2L), eq(List.of(new GuestCartLine(1L, 2))))).thenReturn(TWO_GUITARS);
        mvc.perform(post("/api/cart/merge").cookie(signedIn()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemCount").value(2));
    }

    // ---- GET /api/cart/check (T30) ----

    @Test
    void checkReturnsTheCartWhenItCanBeCheckedOut() throws Exception {
        when(cartService.checkStockForCheckout(2L)).thenReturn(TWO_GUITARS);

        mvc.perform(get("/api/cart/check").cookie(signedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2199.98));
    }

    @Test
    void checkListsEveryShortLineInErrorDetails() throws Exception {
        when(cartService.checkStockForCheckout(2L)).thenThrow(new OutOfStockException(List.of(
                new StockProblem(1L, "Stratocaster", 6, 4, false),
                new StockProblem(9L, "Old Keyboard", 1, 0, true))));

        mvc.perform(get("/api/cart/check").cookie(signedIn()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("OUT_OF_STOCK"))
                .andExpect(jsonPath("$.error.message").value("Not enough stock for 2 items in your cart: "
                        + "Only 4 of Stratocaster left in stock; Old Keyboard is no longer available"))
                .andExpect(jsonPath("$.error.details.length()").value(2))
                .andExpect(jsonPath("$.error.details[0].itemId").value(1))
                .andExpect(jsonPath("$.error.details[0].name").value("Stratocaster"))
                .andExpect(jsonPath("$.error.details[0].requested").value(6))
                .andExpect(jsonPath("$.error.details[0].available").value(4))
                .andExpect(jsonPath("$.error.details[0].discontinued").value(false))
                .andExpect(jsonPath("$.error.details[1].discontinued").value(true));
    }

    @Test
    void checkOfEmptyCartIs409CartEmptyWithoutDetails() throws Exception {
        when(cartService.checkStockForCheckout(2L)).thenThrow(new ConflictException("CART_EMPTY", "Your cart is empty"));

        mvc.perform(get("/api/cart/check").cookie(signedIn()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("CART_EMPTY"))
                .andExpect(jsonPath("$.error.details").doesNotExist());
    }

    @Test
    void checkNeedsSignIn() throws Exception {
        mvc.perform(get("/api/cart/check")).andExpect(status().isUnauthorized());
    }

    @Test
    void aFractionalQuantityIsRefusedNotRoundedDown() throws Exception {
        mvc.perform(post("/api/cart/items").cookie(signedIn()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":1,\"quantity\":1.9}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
        verifyNoInteractions(cartService);
    }
}
