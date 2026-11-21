package ca.yorku.eecs4413.estore.controller.dto;

import ca.yorku.eecs4413.estore.service.AddressDetails;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * AddressInput from the API contract. Sizes match the {@code addresses} table.
 *
 * @param fullName optional here: the backend uses the customer's own name when it is blank
 *                 (open question in the contract, since the forms have no such field yet)
 * @param country  optional, defaults to Canada
 */
public record AddressInput(
        @Size(max = 200) String fullName,
        @NotBlank @Size(max = 200) String street,
        @NotBlank @Size(max = 100) String city,
        @NotBlank @Size(max = 50) String province,
        @Size(max = 50) String country,
        @NotBlank @Size(max = 20) String postalCode,
        @Size(max = 20) String phone) {

    public AddressDetails toDetails() {
        return new AddressDetails(fullName, street, city, province, country, postalCode, phone);
    }
}
