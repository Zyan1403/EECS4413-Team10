package ca.yorku.eecs4413.estore.service;

/**
 * New profile details (C07). The whole profile is sent every time, except the card, which is
 * only sent when the customer typed a new one.
 *
 * @param phone           optional
 * @param shippingAddress replaces the default shipping address; null removes it
 * @param billingAddress  replaces the default billing address; null removes it
 * @param cardAction      what to do with the saved card
 * @param card            the new card when {@code cardAction} is {@code REPLACE}, otherwise null
 */
public record AccountUpdate(
        String firstName,
        String lastName,
        String phone,
        AddressDetails shippingAddress,
        AddressDetails billingAddress,
        CardAction cardAction,
        CardDetails card) {

    /** What to do with the saved default card. */
    public enum CardAction {
        /** The card field was left out: keep the saved card. */
        KEEP,
        /** The card field was null: delete the saved card. */
        REMOVE,
        /** A new card was sent: it becomes the default. */
        REPLACE
    }
}
