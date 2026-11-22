package ca.yorku.eecs4413.estore.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.AccountResponse;
import ca.yorku.eecs4413.estore.controller.dto.OrderResponse;
import ca.yorku.eecs4413.estore.controller.dto.PageResponse;
import ca.yorku.eecs4413.estore.controller.dto.UpdateAccountRequest;
import ca.yorku.eecs4413.estore.service.AccountService;
import ca.yorku.eecs4413.estore.service.OrderService;
import ca.yorku.eecs4413.estore.service.SignedInUser;
import jakarta.validation.Valid;

/**
 * The signed-in customer's own profile and purchase history (C06–C08). Every endpoint needs
 * the login cookie: SecurityConfig returns 401 without it.
 */
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;
    private final OrderService orderService;

    public AccountController(AccountService accountService, OrderService orderService) {
        this.accountService = accountService;
        this.orderService = orderService;
    }

    /** {@code GET /api/account}: details plus the default addresses and card (C06). */
    @GetMapping
    public AccountResponse getAccount(@AuthenticationPrincipal SignedInUser me) {
        return AccountResponse.from(accountService.getAccount(me.id()));
    }

    /** {@code PUT /api/account}: saves new details and defaults, returns the updated account (C07). */
    @PutMapping
    public AccountResponse updateAccount(@AuthenticationPrincipal SignedInUser me,
            @Valid @RequestBody UpdateAccountRequest request) {
        return AccountResponse.from(accountService.updateAccount(me.id(), request.toAccountUpdate()));
    }

    /** {@code GET /api/account/orders?page=0&size=20}: purchase history, newest first (C08). */
    @GetMapping("/orders")
    public PageResponse<OrderResponse> orders(@AuthenticationPrincipal SignedInUser me,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(orderService.purchaseHistory(me.id(), page, size), OrderResponse::from);
    }

    /** {@code GET /api/account/orders/{id}}: one of the user's orders, or 404 if it isn't theirs. */
    @GetMapping("/orders/{id}")
    public OrderResponse order(@AuthenticationPrincipal SignedInUser me, @PathVariable long id) {
        return OrderResponse.from(orderService.customerOrder(me.id(), id));
    }
}
