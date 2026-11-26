package ca.yorku.eecs4413.estore.controller.dto;

import ca.yorku.eecs4413.estore.service.NewCustomer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of {@code POST /api/auth/register}, as in the API contract. */
public record RegisterRequest(
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull @Size(min = 8, max = 72) String password,
        @Size(max = 20) String phone,
        @Valid AddressInput shippingAddress,
        @Valid AddressInput billingAddress,
        @Valid CardInput paymentMethod) {

    public NewCustomer toNewCustomer() {
        return new NewCustomer(firstName, lastName, email, password, phone,
                shippingAddress == null ? null : shippingAddress.toDetails(),
                billingAddress == null ? null : billingAddress.toDetails(),
                paymentMethod == null ? null : paymentMethod.toDetails());
    }

    /** Never print the password, e.g. in a log line or a failed test. */
    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + ", password=***]";
    }
}
