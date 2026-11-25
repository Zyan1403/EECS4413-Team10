package ca.yorku.eecs4413.estore.service;

/**
 * Charges a card through the separate payment service (C38). An interface, so checkout can be
 * tested without the service running, and so the mock bank could be swapped for a real one.
 */
public interface PaymentGateway {

    /**
     * Asks the payment service to approve a charge. A declined card is a normal answer, not an
     * exception.
     *
     * @throws PaymentUnavailableException if the service can't be reached or answers with an error
     */
    PaymentResult authorize(PaymentRequest request);
}
