package ca.yorku.eecs4413.estore.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.CheckoutPreviewResponse;
import ca.yorku.eecs4413.estore.controller.dto.CheckoutRegisterRequest;
import ca.yorku.eecs4413.estore.controller.dto.CheckoutRegisterResponse;
import ca.yorku.eecs4413.estore.controller.dto.CheckoutRequest;
import ca.yorku.eecs4413.estore.controller.dto.OrderResponse;
import ca.yorku.eecs4413.estore.controller.security.AuthCookie;
import ca.yorku.eecs4413.estore.service.CheckoutService;
import ca.yorku.eecs4413.estore.service.CheckoutSignUpService;
import ca.yorku.eecs4413.estore.service.CheckoutSignUpService.CheckoutSignUp;
import ca.yorku.eecs4413.estore.service.SignedInUser;
import jakarta.validation.Valid;

/**
 * Checkout (C33–C44). Needs the login cookie: a signed-out shopper is asked to sign in (C30) and
 * then merges their guest cart with {@code POST /api/cart/merge}, or creates an account here
 * with {@code POST /api/checkout/register}, which keeps the cart in one step (C31, C32).
 */
@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final CheckoutSignUpService checkoutSignUpService;
    private final boolean secureCookie;

    public CheckoutController(CheckoutService checkoutService, CheckoutSignUpService checkoutSignUpService,
            @Value("${app.auth.cookie-secure}") boolean secureCookie) {
        this.checkoutService = checkoutService;
        this.checkoutSignUpService = checkoutSignUpService;
        this.secureCookie = secureCookie;
    }

    /**
     * {@code POST /api/checkout/register}: "Create an account" on the way to checkout (C31, C32).
     * Open to signed-out shoppers. Creates the account with its default shipping and billing
     * addresses, moves the guest cart into it, and signs in: 201 with the user and their cart,
     * and the {@code AUTH_TOKEN} cookie set. The browser should then clear its guest cart and go
     * to {@code GET /api/checkout}. 409 EMAIL_TAKEN or 400 if the details are invalid; nothing
     * is saved then.
     */
    @PostMapping("/register")
    public ResponseEntity<CheckoutRegisterResponse> register(@Valid @RequestBody CheckoutRegisterRequest request) {
        CheckoutSignUp signUp = checkoutSignUpService.signUp(request.toNewCustomer(), request.toGuestLines());
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE,
                        AuthCookie.create(signUp.session().token(), signUp.session().validFor(), secureCookie)
                                .toString())
                .body(CheckoutRegisterResponse.from(signUp));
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
