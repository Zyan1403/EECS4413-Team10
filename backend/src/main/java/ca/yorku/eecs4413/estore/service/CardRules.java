package ca.yorku.eecs4413.estore.service;

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import ca.yorku.eecs4413.estore.model.PaymentMethod;

/**
 * Checks a typed card and keeps only what may be saved. Shared by registration and the
 * profile page, so both apply the same rules. Field names in errors match the JSON
 * ({@code paymentMethod.cardNumber}, {@code paymentMethod.expiry}).
 */
final class CardRules {

    private CardRules() {
    }

    /** A card that passed the checks: everything except the full number and the CVV. */
    record CheckedCard(String cardHolder, String brand, String last4, YearMonth expiry) {

        /** The row to save, with a mock token standing in for one issued by the payment service. */
        PaymentMethod toPaymentMethod(long userId) {
            return new PaymentMethod(null, userId, cardHolder, brand, last4, expiry.getMonthValue(),
                    expiry.getYear(), "tok_" + UUID.randomUUID(), null, true, null);
        }
    }

    /**
     * @param thisMonth today's month; a card is valid until the end of its expiry month
     * @throws BadRequestException if the number is not 13 to 19 digits, or the expiry is not
     *                             MM/YY or is in the past
     */
    static CheckedCard check(CardDetails card, YearMonth thisMonth) {
        String digits = card.cardNumber() == null ? "" : card.cardNumber().replace(" ", "");
        if (!digits.matches("\\d{13,19}")) {
            throw invalid("paymentMethod.cardNumber", "must be 13 to 19 digits");
        }
        String text = card.expiry();
        if (text == null || !text.matches("(0[1-9]|1[0-2])/\\d{2}")) {
            throw invalid("paymentMethod.expiry", "must be MM/YY");
        }
        YearMonth expiry = YearMonth.of(2000 + Integer.parseInt(text.substring(3)), Integer.parseInt(text.substring(0, 2)));
        if (expiry.isBefore(thisMonth)) {
            throw invalid("paymentMethod.expiry", "must not be in the past");
        }
        return new CheckedCard(card.cardHolder().trim(), cardBrand(digits), digits.substring(digits.length() - 4), expiry);
    }

    /** The card network, from the number's leading digits. */
    static String cardBrand(String digits) {
        int first2 = Integer.parseInt(digits.substring(0, 2));
        int first4 = Integer.parseInt(digits.substring(0, 4));
        if (digits.startsWith("4")) {
            return "VISA";
        }
        if ((first2 >= 51 && first2 <= 55) || (first4 >= 2221 && first4 <= 2720)) {
            return "MASTERCARD";
        }
        if (first2 == 34 || first2 == 37) {
            return "AMEX";
        }
        if (digits.startsWith("6011") || first2 == 65) {
            return "DISCOVER";
        }
        return "OTHER";
    }

    static BadRequestException invalid(String field, String message) {
        return new BadRequestException(field + ": " + message, List.of(new FieldProblem(field, message)));
    }
}
