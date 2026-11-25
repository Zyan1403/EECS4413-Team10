package ca.yorku.eecs4413.payment;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The mock bank. Every valid request is counted, and every 3rd one is denied, so a demo or a
 * test can reliably see both outcomes. Approved payments get a reference like {@code PAY-7F3A9C21}.
 * The counter is atomic, so concurrent requests are counted exactly once each.
 */
public class PaymentAuthorizer {

    private final AtomicLong requests = new AtomicLong();

    /** Decides one payment. Call only with a request that already passed validation. */
    public AuthorizeResponse authorize() {
        long n = requests.incrementAndGet();
        if (n % 3 == 0) {
            return AuthorizeResponse.denied("DECLINED");
        }
        String reference = "PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return AuthorizeResponse.approved(reference);
    }
}
