package ca.yorku.eecs4413.estore.service;

/**
 * Everything a new customer enters on the register form (C01–C03) or when creating an account
 * at checkout (C31).
 *
 * @param password        the plain password; only its BCrypt hash is ever stored
 * @param phone           optional
 * @param shippingAddress optional; saved as the customer's default shipping address
 * @param billingAddress  optional; saved as the customer's default billing address
 * @param paymentMethod   optional; saved as the customer's default card
 */
public record NewCustomer(
        String firstName,
        String lastName,
        String email,
        String password,
        String phone,
        AddressDetails shippingAddress,
        AddressDetails billingAddress,
        CardDetails paymentMethod) {

    /** Never print the password, e.g. in a log line or a failed test. */
    @Override
    public String toString() {
        return "NewCustomer[email=" + email + ", password=***]";
    }
}
