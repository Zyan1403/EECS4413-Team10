package ca.yorku.eecs4413.estore.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.AddToCartRequest;
import ca.yorku.eecs4413.estore.controller.dto.CartQuantityRequest;
import ca.yorku.eecs4413.estore.controller.dto.CartResponse;
import ca.yorku.eecs4413.estore.controller.dto.GuestCartRequest;
import ca.yorku.eecs4413.estore.service.CartService;
import ca.yorku.eecs4413.estore.service.SignedInUser;
import jakarta.validation.Valid;

/**
 * Shopping cart (C22–C27, C32). Every endpoint returns the whole cart with its live total, so
 * the page can redraw from one response.
 *
 * <p>{@code POST /api/cart/guest} is public: a signed-out shopper's cart lives in the browser
 * and is sent here only to be priced. Everything else needs the login cookie.
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    /** {@code GET /api/cart}: the signed-in user's saved cart (C23). */
    @GetMapping
    public CartResponse getCart(@AuthenticationPrincipal SignedInUser me) {
        return CartResponse.from(cartService.getCart(me.id()));
    }

    /**
     * {@code GET /api/cart/check}: can the saved cart be checked out as it is? 200 with the cart
     * if so; otherwise 409 OUT_OF_STOCK listing every short line in {@code error.details}, or
     * 409 CART_EMPTY (C29). For the cart page's Checkout button; checkout repeats the check.
     */
    @GetMapping("/check")
    public CartResponse checkCart(@AuthenticationPrincipal SignedInUser me) {
        return CartResponse.from(cartService.checkStockForCheckout(me.id()));
    }

    /** {@code POST /api/cart/items}: adds a product, or more of one already in the cart (C22). */
    @PostMapping("/items")
    public CartResponse addItem(@AuthenticationPrincipal SignedInUser me,
            @Valid @RequestBody AddToCartRequest request) {
        return CartResponse.from(cartService.addItem(me.id(), request.itemId(), request.quantity()));
    }

    /** {@code PUT /api/cart/items/{itemId}}: sets how many of a product are in the cart (C24). */
    @PutMapping("/items/{itemId}")
    public CartResponse changeQuantity(@AuthenticationPrincipal SignedInUser me, @PathVariable long itemId,
            @Valid @RequestBody CartQuantityRequest request) {
        return CartResponse.from(cartService.changeQuantity(me.id(), itemId, request.quantity()));
    }

    /** {@code DELETE /api/cart/items/{itemId}}: takes a product out of the cart (C25). */
    @DeleteMapping("/items/{itemId}")
    public CartResponse removeItem(@AuthenticationPrincipal SignedInUser me, @PathVariable long itemId) {
        return CartResponse.from(cartService.removeItem(me.id(), itemId));
    }

    /** {@code POST /api/cart/guest}: prices a signed-out shopper's cart. Saves nothing. */
    @PostMapping("/guest")
    public CartResponse priceGuestCart(@Valid @RequestBody GuestCartRequest request) {
        return CartResponse.from(cartService.priceGuestCart(request.toGuestLines()));
    }

    /**
     * {@code POST /api/cart/merge}: after signing in, moves the guest cart into the saved one
     * (C32). The browser should clear its guest cart once this succeeds.
     */
    @PostMapping("/merge")
    public CartResponse mergeGuestCart(@AuthenticationPrincipal SignedInUser me,
            @Valid @RequestBody GuestCartRequest request) {
        return CartResponse.from(cartService.mergeGuestCart(me.id(), request.toGuestLines()));
    }
}
