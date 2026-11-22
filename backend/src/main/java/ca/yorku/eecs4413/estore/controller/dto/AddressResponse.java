package ca.yorku.eecs4413.estore.controller.dto;

import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.Order;

/**
 * The Address shape from the API contract: AddressInput plus {@code id}.
 *
 * @param id null for the copy of the address kept on an order
 */
public record AddressResponse(
        Long id,
        String fullName,
        String street,
        String city,
        String province,
        String country,
        String postalCode,
        String phone) {

    /** A saved address, or null if there is none. */
    public static AddressResponse from(Address a) {
        if (a == null) {
            return null;
        }
        return new AddressResponse(a.id(), a.fullName(), a.street(), a.city(), a.province(), a.country(),
                a.postalCode(), a.phone());
    }

    /** The shipping address copied onto an order at checkout. */
    public static AddressResponse shippingOf(Order o) {
        return new AddressResponse(null, o.shipFullName(), o.shipStreet(), o.shipCity(), o.shipProvince(),
                o.shipCountry(), o.shipPostalCode(), o.shipPhone());
    }
}
