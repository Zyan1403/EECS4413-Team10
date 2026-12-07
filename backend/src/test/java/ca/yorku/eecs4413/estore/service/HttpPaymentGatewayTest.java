package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

/** Tests the HTTP call to the payment service against a mock server: request shape and each kind of answer. */
class HttpPaymentGatewayTest {

    private static final String URL = "http://payments.test/payments/authorize";

    private MockRestServiceServer server;
    private HttpPaymentGateway gateway;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://payments.test");
        server = MockRestServiceServer.bindTo(builder).build();
        gateway = new HttpPaymentGateway(builder.build());
    }

    private static PaymentRequest typed() {
        return PaymentRequest.typedCard("Sam Lee", "4111 1111 1111 1111", "03/28", "123", new BigDecimal("59.99"));
    }

    @Test
    void typedCardSendsNumberExpiryCvvAndAmountButNoToken() {
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.cardHolder").value("Sam Lee"))
                .andExpect(jsonPath("$.cardNumber").value("4111111111111111"))
                .andExpect(jsonPath("$.expiry").value("03/28"))
                .andExpect(jsonPath("$.cvv").value("123"))
                .andExpect(jsonPath("$.amount").value(59.99))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andRespond(withSuccess("{\"approved\":true,\"reference\":\"PAY-7F3A9C21\"}", MediaType.APPLICATION_JSON));

        assertThat(gateway.authorize(typed())).isEqualTo(PaymentResult.approved("PAY-7F3A9C21"));
        server.verify();
    }

    @Test
    void savedCardSendsTokenAndNoCardNumber() {
        server.expect(requestTo(URL))
                .andExpect(jsonPath("$.token").value("tok_sam"))
                .andExpect(jsonPath("$.amount").value(10.00))
                .andExpect(jsonPath("$.cardNumber").doesNotExist())
                .andExpect(jsonPath("$.cvv").doesNotExist())
                .andRespond(withSuccess("{\"approved\":true,\"reference\":\"PAY-00000001\"}", MediaType.APPLICATION_JSON));

        PaymentResult result = gateway.authorize(PaymentRequest.savedCard("Sam Lee", "tok_sam", new BigDecimal("10.00")));

        assertThat(result.approved()).isTrue();
        server.verify();
    }

    @Test
    void declinedIsANormalAnswer() {
        server.expect(requestTo(URL))
                .andRespond(withSuccess("{\"approved\":false,\"reason\":\"DECLINED\"}", MediaType.APPLICATION_JSON));

        assertThat(gateway.authorize(typed())).isEqualTo(PaymentResult.denied());
    }

    @Test
    void cardRejectedAs400CountsAsDeclined() {
        server.expect(requestTo(URL)).andRespond(withBadRequest()
                .body("{\"error\":{\"code\":\"VALIDATION_FAILED\",\"message\":\"cvv: must be 3 or 4 digits\"}}")
                .contentType(MediaType.APPLICATION_JSON));

        assertThat(gateway.authorize(typed()).approved()).isFalse();
    }

    @Test
    void savedCardRejectedAs400CountsAsDeclined() {
        server.expect(requestTo(URL)).andRespond(withBadRequest());

        PaymentResult result = gateway.authorize(PaymentRequest.savedCard("Sam Lee", "tok_bad", new BigDecimal("10.00")));

        assertThat(result).isEqualTo(PaymentResult.denied());
    }

    @Test
    void emptyAnswerMeansUnavailable() {
        server.expect(requestTo(URL)).andRespond(withSuccess());

        assertThatThrownBy(() -> gateway.authorize(typed())).isInstanceOf(PaymentUnavailableException.class);
    }

    @Test
    void unreachableServiceMeansUnavailable() {
        server.expect(requestTo(URL)).andRespond(request -> {
            throw new java.net.ConnectException("Connection refused");
        });

        assertThatThrownBy(() -> gateway.authorize(typed())).isInstanceOf(PaymentUnavailableException.class);
    }

    @Test
    void serverErrorMeansUnavailable() {
        server.expect(requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> gateway.authorize(typed())).isInstanceOf(PaymentUnavailableException.class);
    }

    @Test
    void requestNeverPrintsCardDetails() {
        assertThat(typed().toString()).doesNotContain("4111").doesNotContain("123");
        assertThat(PaymentRequest.savedCard("Sam Lee", "tok_sam", BigDecimal.ONE).toString()).doesNotContain("tok_sam");
    }
}
