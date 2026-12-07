package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import ca.yorku.eecs4413.estore.model.PaymentMethod;

/** The typed-card checks shared by registration, the profile page and checkout. */
class CardRulesTest {

    /** "Today" is November 2026. */
    private static final YearMonth NOV_2026 = YearMonth.of(2026, 11);

    private static CardDetails card(String number, String expiry) {
        return new CardDetails("  Sam Lee ", number, expiry, "123");
    }

    // ---- check ----

    @Test
    void validCardKeepsOnlyHolderBrandLast4AndExpiry() {
        CardRules.CheckedCard checked = CardRules.check(card("4111 1111 1111 1111", "03/28"), NOV_2026);

        assertThat(checked).isEqualTo(new CardRules.CheckedCard("Sam Lee", "VISA", "1111", YearMonth.of(2028, 3)));
    }

    @Test
    void cardExpiringThisMonthIsStillValid() {
        assertThat(CardRules.check(card("4111111111111111", "11/26"), NOV_2026).expiry()).isEqualTo(NOV_2026);
    }

    @Test
    void cardThatExpiredLastMonthIsRejected() {
        assertThatThrownBy(() -> CardRules.check(card("4111111111111111", "10/26"), NOV_2026))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("paymentMethod.expiry: must not be in the past");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "4111", "4111 1111 1111", "41111111111111111111", "4111-1111-1111-1111", "abcd efgh ijkl m" })
    void numberThatIsNotThirteenToNineteenDigitsIsRejected(String number) {
        assertThatThrownBy(() -> CardRules.check(card(number, "03/28"), NOV_2026))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("paymentMethod.cardNumber: must be 13 to 19 digits")
                .satisfies(e -> assertThat(((BadRequestException) e).details())
                        .isEqualTo(List.of(new FieldProblem("paymentMethod.cardNumber", "must be 13 to 19 digits"))));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "3/28", "13/28", "00/28", "03/2028", "03-28", "MM/YY" })
    void expiryThatIsNotMonthSlashYearIsRejected(String expiry) {
        assertThatThrownBy(() -> CardRules.check(card("4111111111111111", expiry), NOV_2026))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("paymentMethod.expiry: must be MM/YY");
    }

    @Test
    void savedRowHasAMockTokenAndNeverTheFullNumber() {
        CardRules.CheckedCard checked = CardRules.check(card("5555 5555 5555 4444", "08/29"), NOV_2026);

        PaymentMethod row = checked.toPaymentMethod(2L);

        assertThat(row.userId()).isEqualTo(2L);
        assertThat(row.cardBrand()).isEqualTo("MASTERCARD");
        assertThat(row.cardLast4()).isEqualTo("4444");
        assertThat(row.expMonth()).isEqualTo(8);
        assertThat(row.expYear()).isEqualTo(2029);
        assertThat(row.token()).startsWith("tok_").doesNotContain("5555");
        assertThat(row.toString()).doesNotContain("5555555555554444");
    }

    // ---- cardBrand ----

    @ParameterizedTest(name = "{0} is {1}")
    @CsvSource({
            "4111111111111111, VISA",
            "5105105105105100, MASTERCARD",  // 51
            "5555555555554444, MASTERCARD",  // 55
            "2221000000000009, MASTERCARD",  // first of the 2-series
            "2720990000000000, MASTERCARD",  // last of the 2-series
            "2220990000000000, OTHER",       // just below the 2-series
            "2721000000000000, OTHER",       // just above the 2-series
            "5600000000000000, OTHER",       // 56 is not Mastercard
            "340000000000009,  AMEX",
            "378282246310005,  AMEX",
            "350000000000000,  OTHER",       // 35 is not Amex
            "6011111111111117, DISCOVER",
            "6500000000000002, DISCOVER",
            "6010000000000000, OTHER",
            "3530111333300000, OTHER" })
    void brandComesFromTheLeadingDigits(String digits, String brand) {
        assertThat(CardRules.cardBrand(digits)).isEqualTo(brand);
    }
}
