package ca.yorku.eecs4413.estore.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.yorku.eecs4413.estore.model.User;

/**
 * Creating an account at checkout (C31, C32, T36): a signed-out shopper with items in their
 * guest cart enters their account details and default addresses, and continues to checkout
 * signed in with the same cart.
 */
@Service
public class CheckoutSignUpService {

    private final IdentityService identityService;
    private final CartService cartService;
    private final TokenService tokenService;

    public CheckoutSignUpService(IdentityService identityService, CartService cartService,
            TokenService tokenService) {
        this.identityService = identityService;
        this.cartService = cartService;
        this.tokenService = tokenService;
    }

    /**
     * Creates the account with its default shipping and billing addresses (and card, if given),
     * moves the guest cart into it, and signs the customer in. All in one transaction: if the
     * account can't be created, nothing is saved and the guest cart stays in the browser.
     *
     * <p>The cart is moved like a sign-in merge ({@link CartService#mergeGuestCart}): quantities
     * are capped at the stock available, and hidden or deleted products are left out, so the
     * returned cart shows exactly what was kept.
     *
     * @param customer   both addresses are required; the card is optional
     * @param guestLines the cart the browser kept while signed out; may be empty
     * @return the session to set as the login cookie, and the new account's cart
     * @throws BadRequestException if an address is missing, the password is too long, or the
     *                             card is invalid or expired
     * @throws ConflictException   {@code EMAIL_TAKEN} if the email already has an account
     */
    @Transactional
    public CheckoutSignUp signUp(NewCustomer customer, List<GuestCartLine> guestLines) {
        if (customer.shippingAddress() == null) {
            throw CardRules.invalid("shippingAddress", "is required");
        }
        if (customer.billingAddress() == null) {
            throw CardRules.invalid("billingAddress", "is required");
        }
        User user = identityService.register(customer);
        CartView cart = cartService.mergeGuestCart(user.id(), guestLines);
        Session session = new Session(user, tokenService.issue(user), tokenService.validFor());
        return new CheckoutSignUp(session, cart);
    }

    /** The result of {@link #signUp}: who is now signed in, and the cart they continue with. */
    public record CheckoutSignUp(Session session, CartView cart) {
    }
}
