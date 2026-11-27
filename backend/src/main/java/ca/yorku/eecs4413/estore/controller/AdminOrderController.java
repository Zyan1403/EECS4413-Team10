package ca.yorku.eecs4413.estore.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.PageResponse;
import ca.yorku.eecs4413.estore.controller.dto.SaleResponse;
import ca.yorku.eecs4413.estore.service.SalesHistoryService;

/**
 * Admin sales history (A01–A05). SecurityConfig lets only admins under {@code /api/admin}:
 * signed out gets 401, a customer 403.
 */
@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final SalesHistoryService salesHistoryService;

    public AdminOrderController(SalesHistoryService salesHistoryService) {
        this.salesHistoryService = salesHistoryService;
    }

    /**
     * {@code GET /api/admin/orders?customerId=2&itemId=9&from=2026-11-01&to=2026-11-30&page=0&size=20}:
     * every order, newest first, each with its customer and lines (A01). Every filter is
     * optional: the customer (A02), a product the order contains (A03), and a date range,
     * inclusive, in UTC (A04). 400 if a date is not {@code YYYY-MM-DD} or {@code from} is after
     * {@code to}.
     */
    @GetMapping
    public PageResponse<SaleResponse> search(
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return PageResponse.from(salesHistoryService.salesHistory(customerId, itemId, from, to, page, size),
                SaleResponse::from);
    }

    /** {@code GET /api/admin/orders/{id}}: one order with its customer, products, prices and quantities (A05). */
    @GetMapping("/{id}")
    public SaleResponse get(@PathVariable long id) {
        return SaleResponse.from(salesHistoryService.order(id));
    }
}
