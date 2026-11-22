package ca.yorku.eecs4413.estore.controller.dto;

import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.Account;

/**
 * The Account shape from the API contract. The addresses and card are the user's defaults,
 * each null when none is saved. Never includes the password hash.
 */
public record AccountResponse(
        long id,
        String email,
        String firstName,
        String lastName,
        String phone,
        AddressResponse shippingAddress,
        AddressResponse billingAddress,
        CardResponse paymentMethod) {

    public static AccountResponse from(Account account) {
        User u = account.user();
        return new AccountResponse(u.id(), u.email(), u.firstName(), u.lastName(), u.phone(),
                AddressResponse.from(account.shippingAddress()),
                AddressResponse.from(account.billingAddress()),
                CardResponse.from(account.paymentMethod()));
    }
}
