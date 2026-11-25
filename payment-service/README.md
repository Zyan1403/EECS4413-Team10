# Payment service

A tiny separate Spring Boot service that pretends to be the bank. The store backend calls it at
checkout; the browser never does. It stores nothing and never logs card details.

Run it: `./mvnw spring-boot:run` (port **8081**, change with `PORT`). Tests: `./mvnw test`.

## `POST /payments/authorize`

```bash
curl -s -X POST localhost:8081/payments/authorize -H 'Content-Type: application/json' -d '{
  "cardHolder": "Ada Lovelace",
  "cardNumber": "4111 1111 1111 1111",
  "expiry": "12/30",
  "cvv": "123",
  "amount": 59.99
}'
```

A saved card is sent by token instead of the number, expiry and CVV:

```bash
curl -s -X POST localhost:8081/payments/authorize -H 'Content-Type: application/json' -d '{
  "cardHolder": "Sam Lee",
  "token": "tok_9f2c71",
  "amount": 59.99
}'
```

Both kinds get the same answers and share one counter.

| Result | Status | Body |
|---|---|---|
| Approved | 200 | `{"approved":true,"reference":"PAY-7F3A9C21"}` |
| Denied | 200 | `{"approved":false,"reason":"DECLINED"}` |
| Bad request | 400 | `{"error":{"code":"VALIDATION_FAILED","message":"...","details":[{"field":"cvv","message":"..."}]}}` |

**Rule:** every 3rd valid request is denied (1st and 2nd approved, 3rd denied, and so on; the counter
restarts when the service restarts). A denied card is a normal answer (200), not an error. The backend
turns it into `402 PAYMENT_DENIED` ("Credit Card Authorization Failed.") for the customer.

Fields: `cardHolder` not blank, `amount` at least 0.01, and either a typed card or a token (not both, not neither):
`cardNumber` 13-19 digits (single spaces allowed), `expiry` `MM/YY`, `cvv` 3-4 digits; or `token` (any non-blank
value; real ones look like `tok_...`). Neither or both is a 400.
