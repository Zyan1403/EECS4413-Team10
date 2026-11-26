package ca.yorku.eecs4413.estore.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.AccountResponse;
import ca.yorku.eecs4413.estore.controller.dto.CustomerResponse;
import ca.yorku.eecs4413.estore.controller.dto.OrderResponse;
import ca.yorku.eecs4413.estore.controller.dto.PageResponse;
import ca.yorku.eecs4413.estore.controller.dto.UpdateCustomerRequest;
import ca.yorku.eecs4413.estore.service.CustomerAdminService;
import jakarta.validation.Valid;

/**
 * Admin customer accounts (A06–A08). SecurityConfig lets only admins under {@code /api/admin}:
 * signed out gets 401, a customer 403.
 */
@RestController
@RequestMapping("/api/admin/customers")
public class AdminCustomerController {

    private final CustomerAdminService customerAdminService;

    public AdminCustomerController(CustomerAdminService customerAdminService) {
        this.customerAdminService = customerAdminService;
    }

    /** {@code GET /api/admin/customers?q=sam&page=0&size=20}: users whose name or email contains q (A06). */
    @GetMapping
    public PageResponse<CustomerResponse> search(@RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(customerAdminService.searchCustomers(q, page, size), CustomerResponse::from);
    }

    /** {@code GET /api/admin/customers/{id}}: details plus default addresses and card (A07). */
    @GetMapping("/{id}")
    public AccountResponse get(@PathVariable long id) {
        return AccountResponse.from(customerAdminService.getCustomer(id));
    }

    /** {@code PUT /api/admin/customers/{id}}: changes the name and phone, returns the account (A08). */
    @PutMapping("/{id}")
    public AccountResponse update(@PathVariable long id, @Valid @RequestBody UpdateCustomerRequest request) {
        return AccountResponse.from(customerAdminService.updateCustomer(id, request.firstName(),
                request.lastName(), request.phone()));
    }

    /** {@code GET /api/admin/customers/{id}/orders?page=0&size=20}: their purchase history, newest first (A07). */
    @GetMapping("/{id}/orders")
    public PageResponse<OrderResponse> orders(@PathVariable long id,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(customerAdminService.purchaseHistory(id, page, size), OrderResponse::from);
    }
}
