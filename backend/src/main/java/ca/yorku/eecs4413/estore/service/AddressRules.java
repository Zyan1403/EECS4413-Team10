package ca.yorku.eecs4413.estore.service;

import ca.yorku.eecs4413.estore.model.Address;

/** Turns a typed address into the row to save. Shared by registration and the profile page. */
final class AddressRules {

    /** The size of {@code addresses.full_name} and {@code orders.ship_full_name}. */
    private static final int MAX_FULL_NAME = 200;

    private AddressRules() {
    }

    /**
     * A default address of this kind, with text trimmed. A blank full name becomes
     * {@code defaultFullName} (the customer's own name, cut to fit), and a blank country becomes Canada.
     *
     * @param id   the saved address to overwrite, or null for a new one
     * @param kind {@code SHIPPING} or {@code BILLING}
     */
    static Address toDefaultAddress(Long id, long userId, String kind, AddressDetails a, String defaultFullName) {
        String fullName = isBlank(a.fullName()) ? shorten(defaultFullName) : a.fullName().trim();
        String country = isBlank(a.country()) ? "Canada" : a.country().trim();
        return new Address(id, userId, kind, fullName, a.street().trim(), a.city().trim(), a.province().trim(),
                country, a.postalCode().trim(), blankToNull(a.phone()), true, null);
    }

    /** A first and a last name of 100 characters each, plus the space, is one more than fits. */
    private static String shorten(String name) {
        if (name.codePointCount(0, name.length()) <= MAX_FULL_NAME) {
            return name;
        }
        return name.substring(0, name.offsetByCodePoints(0, MAX_FULL_NAME));
    }

    static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    static String blankToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }
}
