package ca.yorku.eecs4413.payment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

// The every-3rd-denied counter lives in the controller, so each test gets a fresh one.
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    private static final String VALID = """
            {"cardHolder":"Ada Lovelace","cardNumber":"4111 1111 1111 1111","expiry":"12/30","cvv":"123","amount":59.99}""";

    @Autowired
    MockMvc mvc;

    private org.springframework.test.web.servlet.ResultActions send(String json) throws Exception {
        return mvc.perform(post("/payments/authorize").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void validRequestIsAnsweredWith200Either_Way() throws Exception {
        send(VALID).andExpect(status().isOk()).andExpect(jsonPath("$.approved").value(true))
                .andExpect(jsonPath("$.reference").exists()).andExpect(jsonPath("$.reason").doesNotExist());
        send(VALID).andExpect(status().isOk()).andExpect(jsonPath("$.approved").value(true));
        send(VALID).andExpect(status().isOk()).andExpect(jsonPath("$.approved").value(false))
                .andExpect(jsonPath("$.reason").value("DECLINED")).andExpect(jsonPath("$.reference").doesNotExist());
    }

    @Test
    void badCardNumberIs400() throws Exception {
        send(VALID.replace("4111 1111 1111 1111", "12ab")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details[0].field").value("cardNumber"));
    }

    @Test
    void badExpiryAndCvvAreBothReported() throws Exception {
        send(VALID.replace("12/30", "13/30").replace("123", "1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.details.length()").value(2));
    }

    @Test
    void nonPositiveAmountIs400() throws Exception {
        send(VALID.replace("59.99", "0")).andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonIs400() throws Exception {
        send("{oops").andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    private static final String TOKEN = """
            {"cardHolder":"Sam Lee","token":"tok_9f2cA1-b_3","amount":59.99}""";

    @Test
    void savedCardByTokenIsAnsweredLikeATypedCard() throws Exception {
        send(TOKEN).andExpect(status().isOk()).andExpect(jsonPath("$.approved").value(true))
                .andExpect(jsonPath("$.reference").exists());
    }

    @Test
    void tokenAndTypedCardsShareTheEveryThirdDeniedCounter() throws Exception {
        send(TOKEN).andExpect(jsonPath("$.approved").value(true));
        send(VALID).andExpect(jsonPath("$.approved").value(true));
        send(TOKEN).andExpect(status().isOk()).andExpect(jsonPath("$.approved").value(false))
                .andExpect(jsonPath("$.reason").value("DECLINED"));
        send(VALID).andExpect(jsonPath("$.approved").value(true));
    }

    @Test
    void anyNonBlankTokenIsAccepted() throws Exception {
        send(TOKEN.replace("tok_9f2cA1-b_3", "abc")).andExpect(status().isOk());
    }

    @Test
    void blankTokenIs400() throws Exception {
        send(TOKEN.replace("tok_9f2cA1-b_3", "  ")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    @Test
    void tokenPlusTypedCardIs400() throws Exception {
        send(VALID.replace("\"cardHolder\"", "\"token\":\"tok_abc\",\"cardHolder\"")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details[0].field").value("token"));
    }

    @Test
    void neitherTokenNorCardIs400WithEachMissingField() throws Exception {
        send("""
                {"cardHolder":"Sam Lee","amount":5}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details.length()").value(3));
    }

    @Test
    void tokenRequestStillNeedsCardHolderAndAmount() throws Exception {
        send("""
                {"token":"tok_abc"}""").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.details.length()").value(2));
    }
}
