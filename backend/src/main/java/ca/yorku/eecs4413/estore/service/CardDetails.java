package ca.yorku.eecs4413.estore.service;

/**
 * A card as the customer typed it. The full number and the CVV only pass through memory:
 * services save just the brand, the last four digits and the expiry.
 *
 * @param cardNumber 13 to 19 digits, spaces allowed
 * @param expiry     {@code MM/YY}
 * @param cvv        optional when saving a card; only checkout needs it
 */
public record CardDetails(
        String cardHolder,
        String cardNumber,
        String expiry,
        String cvv) {

    /** Never print the card number or CVV, e.g. in a log line or a failed test. */
    @Override
    public String toString() {
        return "CardDetails[cardHolder=" + cardHolder + ", cardNumber=****, expiry=" + expiry + ", cvv=***]";
    }
}
