package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import ca.yorku.eecs4413.estore.model.User;

/**
 * Passwords, card numbers, CVVs and login tokens must never show up when one of these objects
 * is printed, e.g. in a log line or a failed test's message.
 */
class SecretsNeverPrintedTest {

    private static final String PASSWORD = "Hunter2-secret-pw";
    private static final String CARD_NUMBER = "4111111111111111";
    private static final String CVV = "987";
    private static final CardDetails CARD = new CardDetails("Sam Lee", CARD_NUMBER, "03/28", CVV);

    @Test
    void newCustomerHidesThePasswordAndTheCard() {
        NewCustomer customer = new NewCustomer("Sam", "Lee", "sam@example.com", PASSWORD, null, null, null, CARD);

        assertThat(customer.toString())
                .contains("sam@example.com")
                .doesNotContain(PASSWORD)
                .doesNotContain(CARD_NUMBER)
                .doesNotContain(CVV);
    }

    @Test
    void cardDetailsHideTheNumberAndCvv() {
        assertThat(CARD.toString())
                .contains("Sam Lee", "03/28")
                .doesNotContain(CARD_NUMBER)
                .doesNotContain("1111")
                .doesNotContain(CVV);
    }

    @Test
    void sessionHidesTheToken() {
        User sam = new User(2L, "sam@example.com", "$2a$10$hash", "Sam", "Lee", null, "CUSTOMER", null, null);
        String token = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIyIn0.signature-part";

        String printed = new Session(sam, token, Duration.ofHours(2)).toString();

        assertThat(printed)
                .contains("sam@example.com")
                .doesNotContain(token)
                .doesNotContain("signature-part")
                .doesNotContain("$2a$10$hash");
    }
}
