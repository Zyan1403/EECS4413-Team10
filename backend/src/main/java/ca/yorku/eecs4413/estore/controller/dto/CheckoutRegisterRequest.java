package ca.yorku.eecs4413.estore.controller.dto;

import java.util.List;

import ca.yorku.eecs4413.estore.controller.dto.GuestCartRequest.Line;
import ca.yorku.eecs4413.estore.service.GuestCartLine;
import ca.yorku.eecs4413.estore.service.NewCustomer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/checkout/register} (C31, C32): the register form's fields, with both
 * default addresses required, plus the guest cart from localStorage in the same shape as
 * {@code POST /api/cart/merge}:
 *
 * <pre>
 * { "firstName": "Ada", "lastName": "Lovelace", "email": "ada@example.com", "password": "...",
 *   "phone": "416-555-0100",
 *   "shippingAddress": { "street": "...", "city": "...", "province": "ON", "postalCode": "M3J 1P3" },
 *   "billingAddress":  { ... },
 *   "paymentMethod":   { ... },                       (optional)
 *   "items": [ { "itemId": 1, "quantity": 2 } ] }
 * </pre>
 */
public record CheckoutRegisterRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull @Size(min = 8, max = 72) String password,
        @Size(max = 20) String phone,
        @NotNull @Valid AddressInput shippingAddress,
        @NotNull @Valid AddressInput billingAddress,
        @Valid CardInput paymentMethod,
        @NotNull @Size(max = CartLimits.MAX_LINES) List<@NotNull @Valid Line> items) {

    public NewCustomer toNewCustomer() {
        return new NewCustomer(firstName, lastName, email, password, phone, shippingAddress.toDetails(),
                billingAddress.toDetails(), paymentMethod == null ? null : paymentMethod.toDetails());
    }

    public List<GuestCartLine> toGuestLines() {
        return items.stream().map(l -> new GuestCartLine(l.itemId(), l.quantity())).toList();
    }

    /** Never print the password, e.g. in a log line or a failed test. */
    @Override
    public String toString() {
        return "CheckoutRegisterRequest[email=" + email + ", password=***, items=" + items + "]";
    }
}
