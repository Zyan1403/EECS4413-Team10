package ca.yorku.eecs4413.payment;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/** {@code POST /payments/authorize}: approves or declines a card payment. Internal: only the store backend calls it. */
@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentAuthorizer authorizer = new PaymentAuthorizer();

    @PostMapping("/authorize")
    public AuthorizeResponse authorize(@Valid @RequestBody AuthorizeRequest request) {
        return authorizer.authorize();
    }
}
