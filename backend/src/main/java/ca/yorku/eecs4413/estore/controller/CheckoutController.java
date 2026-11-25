package ca.yorku.eecs4413.estore.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.CheckoutPreviewResponse;
import ca.yorku.eecs4413.estore.controller.dto.CheckoutRequest;
import ca.yorku.eecs4413.estore.controller.dto.OrderResponse;
import ca.yorku.eecs4413.estore.service.CheckoutService;
import ca.yorku.eecs4413.estore.service.SignedInUser;
import jakarta.validation.Valid;

/**
 * Checkout (C33–C44). Needs the login cookie: a signed-out shopper is asked to sign in or
 * register first (C30), then merges their guest cart with {@code POST /api/cart/merge}.
 */
@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    /**
     * {@code GET /api/checkout}: the checkout page before "Confirm order": cart, tax, total and
     * the saved address and card to pre-load (C33, C34). 409 if the cart is empty or short of stock.
     */
    @GetMapping
    public CheckoutPreviewResponse preview(@AuthenticationPrincipal SignedInUser me) {
        return CheckoutPreviewResponse.from(checkoutService.preview(me.id()));
    }

    /**
     * {@code POST /api/checkout}: "Confirm order" (C37). 201 with the order summary when the
     * payment is approved (C39). Otherwise nothing is saved and the cart is kept:
     * 402 PAYMENT_DENIED "Credit Card Authorization Failed." (C43, try again: C44),
     * 409 OUT_OF_STOCK or CART_EMPTY, 400 for a missing or invalid address or card,
     * 503 PAYMENT_UNAVAILABLE if the payment service is down.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@AuthenticationPrincipal SignedInUser me,
            @Valid @RequestBody CheckoutRequest request) {
        return OrderResponse.from(checkoutService.checkout(me.id(), request.toDetails()));
    }
}
