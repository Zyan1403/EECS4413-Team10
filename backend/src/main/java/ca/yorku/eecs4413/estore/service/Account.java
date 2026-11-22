package ca.yorku.eecs4413.estore.service;

import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.PaymentMethod;
import ca.yorku.eecs4413.estore.model.User;

/**
 * A customer's profile: their details plus the defaults checkout pre-loads (C06, C33, C34).
 *
 * @param shippingAddress default shipping address, or null if none is saved
 * @param billingAddress  default billing address, or null if none is saved
 * @param paymentMethod   default card, or null if none is saved
 */
public record Account(User user, Address shippingAddress, Address billingAddress, PaymentMethod paymentMethod) {
}
