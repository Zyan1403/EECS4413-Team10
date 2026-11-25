package ca.yorku.eecs4413.estore.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * {@link PaymentGateway} that calls the payment service (T32) at {@code app.payment.url}:
 * {@code POST /payments/authorize} with either {@code {cardHolder, cardNumber, expiry, cvv,
 * amount}} or {@code {cardHolder, token, amount}}, answered by {@code {"approved": true,
 * "reference": "PAY-..."}} or {@code {"approved": false, "reason": "DECLINED"}}.
 *
 * <p>Timeouts are short because checkout holds row locks on the items being bought while it
 * waits. Card details are never logged.
 */
@Component
public class HttpPaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(HttpPaymentGateway.class);

    private final RestClient client;

    @Autowired
    public HttpPaymentGateway(RestClient.Builder builder, @Value("${app.payment.url}") String baseUrl) {
        this(builder.baseUrl(baseUrl).requestFactory(timeouts()).build());
    }

    /** Lets tests pass a client bound to a mock server. */
    HttpPaymentGateway(RestClient client) {
        this.client = client;
    }

    private static SimpleClientHttpRequestFactory timeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        return factory;
    }

    /** The payment service's JSON answer. */
    record Reply(boolean approved, String reference, String reason) {
    }

    @Override
    public PaymentResult authorize(PaymentRequest request) {
        Reply reply;
        try {
            reply = client.post()
                    .uri("/payments/authorize")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body(request))
                    .retrieve()
                    .body(Reply.class);
        } catch (HttpClientErrorException e) {
            // The service rejected the card details themselves (e.g. a malformed number): to the
            // customer that is the same as a declined card. Only the status is logged.
            log.warn("Payment service rejected a {} charge with HTTP {}",
                    request.usesToken() ? "saved-card" : "typed-card", e.getStatusCode().value());
            return PaymentResult.denied();
        } catch (RestClientException e) {
            log.error("Payment service unavailable: {}", e.getClass().getSimpleName());
            throw new PaymentUnavailableException();
        }
        if (reply == null) {
            throw new PaymentUnavailableException();
        }
        return reply.approved() ? PaymentResult.approved(reply.reference()) : PaymentResult.denied();
    }

    /** Only the fields for this kind of charge, so the service can tell the two apart. */
    private static Map<String, Object> body(PaymentRequest r) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("cardHolder", r.cardHolder());
        if (r.usesToken()) {
            body.put("token", r.token());
        } else {
            body.put("cardNumber", r.cardNumber());
            body.put("expiry", r.expiry());
            body.put("cvv", r.cvv());
        }
        BigDecimal amount = r.amount();
        body.put("amount", amount);
        return body;
    }
}
