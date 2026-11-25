package ca.yorku.eecs4413.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class PaymentAuthorizerTest {

    @Test
    void everyThirdRequestIsDenied() {
        PaymentAuthorizer a = new PaymentAuthorizer();
        assertTrue(a.authorize().approved());
        assertTrue(a.authorize().approved());
        AuthorizeResponse third = a.authorize();
        assertFalse(third.approved());
        assertEquals("DECLINED", third.reason());
        assertTrue(a.authorize().approved());
    }

    @Test
    void approvedPaymentsGetAReference() {
        AuthorizeResponse r = new PaymentAuthorizer().authorize();
        assertTrue(r.reference().matches("PAY-[0-9A-F]{8}"));
    }

    @Test
    void concurrentRequestsAreCountedExactlyOnce() throws Exception {
        PaymentAuthorizer a = new PaymentAuthorizer();
        AtomicInteger denied = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(16);
        for (int i = 0; i < 900; i++) {
            pool.submit(() -> {
                if (!a.authorize().approved()) {
                    denied.incrementAndGet();
                }
            });
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(300, denied.get());
    }
}
