# API test cases (T42)

Back-end test cases for every endpoint of the store API and the mock payment service.

Start the stack first (`docker compose up --build`, see the [root README](../README.md)).

## Postman

Import `estore.postman_collection.json` and run the **whole collection** with the Collection Runner.
Requests build on each other (sign-in cookie, ids saved in collection variables), and the checkout
requests loop because the payment service denies every 3rd request, which only works in a run.

From the command line:

```bash
npx newman run postman/estore.postman_collection.json
```

For another server, change the `baseUrl` and `paymentUrl` collection variables.

## curl

```bash
bash postman/curl-tests.sh
VERBOSE=1 bash postman/curl-tests.sh   # also print every response
```

On Windows, run it in Git Bash. `BASE_URL` and `PAYMENT_URL` point it at another server.

Each run creates test customers, a test product and orders. To reset the database:
`docker compose down -v`.
