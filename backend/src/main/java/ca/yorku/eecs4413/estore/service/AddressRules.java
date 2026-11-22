package ca.yorku.eecs4413.estore.service;

import ca.yorku.eecs4413.estore.model.Address;

/** Turns a typed address into the row to save. Shared by registration and the profile page. */
final class AddressRules {

    private AddressRules() {
    }

    /**
     * A default address of this kind, with text trimmed. A blank full name becomes
     * {@code defaultFullName} (the customer's own name), and a blank country becomes Canada.
     *
     * @param id   the saved address to overwrite, or null for a new one
     * @param kind {@code SHIPPING} or {@code BILLING}
     */
    static Address toDefaultAddress(Long id, long userId, String kind, AddressDetails a, String defaultFullName) {
        String fullName = isBlank(a.fullName()) ? defaultFullName : a.fullName().trim();
        String country = isBlank(a.country()) ? "Canada" : a.country().trim();
        return new Address(id, userId, kind, fullName, a.street().trim(), a.city().trim(), a.province().trim(),
                country, a.postalCode().trim(), blankToNull(a.phone()), true, null);
    }

    static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    static String blankToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }
}
