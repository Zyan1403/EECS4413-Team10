package ca.yorku.eecs4413.estore.service;

/**
 * An address as the customer typed it, before it is saved. Used by registration now, and
 * meant for the account and checkout forms later.
 *
 * @param fullName who the parcel is addressed to; if blank, the customer's own name is used
 * @param country  if blank, {@code Canada}
 * @param phone    optional
 */
public record AddressDetails(
        String fullName,
        String street,
        String city,
        String province,
        String country,
        String postalCode,
        String phone) {
}
