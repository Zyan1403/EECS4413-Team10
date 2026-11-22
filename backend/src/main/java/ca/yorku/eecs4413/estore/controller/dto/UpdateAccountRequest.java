package ca.yorku.eecs4413.estore.controller.dto;

import ca.yorku.eecs4413.estore.service.AccountUpdate;
import ca.yorku.eecs4413.estore.service.AccountUpdate.CardAction;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /api/account}, as in the API contract. The whole profile is sent each time,
 * except {@code paymentMethod}, which has three meanings:
 * <ul>
 * <li>left out of the JSON: keep the saved card;</li>
 * <li>{@code "paymentMethod": null}: remove the saved card;</li>
 * <li>a CardInput: replace the saved card.</li>
 * </ul>
 *
 * <p>This is a class with setters rather than a record because Jackson calls a setter only
 * when the property is present in the JSON (even as null), which is how "left out" and "null"
 * are told apart. A record's constructor sees null in both cases.
 */
public class UpdateAccountRequest {

    @NotBlank
    @Size(max = 100)
    private String firstName;

    @NotBlank
    @Size(max = 100)
    private String lastName;

    @Size(max = 20)
    private String phone;

    /** Replaces the default shipping address; null or left out removes it. */
    @Valid
    private AddressInput shippingAddress;

    /** Replaces the default billing address; null or left out removes it. */
    @Valid
    private AddressInput billingAddress;

    @Valid
    private CardInput paymentMethod;

    /** True once Jackson has seen a {@code paymentMethod} property, null or not. */
    private boolean paymentMethodSent;

    public AccountUpdate toAccountUpdate() {
        CardAction action;
        if (!paymentMethodSent) {
            action = CardAction.KEEP;
        } else if (paymentMethod == null) {
            action = CardAction.REMOVE;
        } else {
            action = CardAction.REPLACE;
        }
        return new AccountUpdate(firstName, lastName, phone,
                shippingAddress == null ? null : shippingAddress.toDetails(),
                billingAddress == null ? null : billingAddress.toDetails(),
                action,
                action == CardAction.REPLACE ? paymentMethod.toDetails() : null);
    }

    public void setPaymentMethod(CardInput paymentMethod) {
        this.paymentMethod = paymentMethod;
        this.paymentMethodSent = true;
    }

    public CardInput getPaymentMethod() {
        return paymentMethod;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public AddressInput getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(AddressInput shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public AddressInput getBillingAddress() {
        return billingAddress;
    }

    public void setBillingAddress(AddressInput billingAddress) {
        this.billingAddress = billingAddress;
    }
}
