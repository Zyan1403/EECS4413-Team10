package ca.yorku.eecs4413.estore.controller.dto;

import ca.yorku.eecs4413.estore.service.CheckoutSignUpService.CheckoutSignUp;

/**
 * Response of {@code POST /api/checkout/register}: the new, now signed-in user and the cart they
 * continue to checkout with. Compare {@code cart} with the guest cart to tell the shopper about
 * anything that was left out or lowered for stock.
 */
public record CheckoutRegisterResponse(UserResponse user, CartResponse cart) {

    public static CheckoutRegisterResponse from(CheckoutSignUp signUp) {
        return new CheckoutRegisterResponse(UserResponse.from(signUp.session().user()),
                CartResponse.from(signUp.cart()));
    }
}
