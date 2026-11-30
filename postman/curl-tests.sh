#!/usr/bin/env bash
# T42: curl test cases for every endpoint. Needs a running stack (docker compose up) with the
# demo accounts from the seed data. Only bash, curl and standard Unix tools; no jq.
#
#   bash postman/curl-tests.sh            one PASS/FAIL line per request
#   VERBOSE=1 bash postman/curl-tests.sh  also print every response body
#
# BASE_URL and PAYMENT_URL override the defaults. Exit status is 1 if anything fails.
# It creates two customers and one product each run (new emails and SKU every time).
set -u

BASE_URL=${BASE_URL:-http://localhost:8080}
PAYMENT_URL=${PAYMENT_URL:-http://localhost:8081}
ADMIN_EMAIL=${ADMIN_EMAIL:-admin@zyansons.test}
ADMIN_PASSWORD=${ADMIN_PASSWORD:-Admin@4413}
PASSWORD='ApiTest@4413'

RUN="$(date +%s)$RANDOM"
EMAIL="curl-$RUN@example.com"
CHECKOUT_EMAIL="curl-checkout-$RUN@example.com"
SKU="CURL-$RUN"
SKU=${SKU:0:20}

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
JAR="$TMP/cookies"
BODY="$TMP/body"
PASSED=0
FAILED=0
STATUS=

pass() { PASSED=$((PASSED + 1)); echo "PASS  $1"; }
fail() { FAILED=$((FAILED + 1)); echo "FAIL  $1"; echo "      $(head -c 400 "$BODY")"; }

# send METHOD URL [JSON]: sets STATUS and writes the response to $BODY, keeping cookies.
send() {
    local args=(-sS -o "$BODY" -w '%{http_code}' -b "$JAR" -c "$JAR" -X "$1" "$2")
    if [ $# -ge 3 ]; then args+=(-H 'Content-Type: application/json' --data-raw "$3"); fi
    : > "$BODY"
    STATUS=$(curl "${args[@]}")
    if [ -n "${VERBOSE:-}" ]; then echo "      $1 $2 -> $STATUS $(cat "$BODY")"; fi
}

# check NAME STATUS TEXT: the last response has this status and contains this text.
check() {
    if [ "$STATUS" = "$2" ] && { [ -z "$3" ] || grep -qF -- "$3" "$BODY"; }; then
        pass "$1"
    else
        fail "$1 (expected $2 containing '$3', got $STATUS)"
    fi
}

# t NAME STATUS TEXT METHOD PATH [JSON]
t() {
    local name=$1 status=$2 text=$3 method=$4 path=$5
    shift 5
    send "$method" "$BASE_URL$path" "$@"
    check "$name" "$status" "$text"
}

# The first "id" number in the last response.
first_id() { grep -o '"id":[0-9]*' "$BODY" | head -1 | cut -d: -f2; }

if ! curl -sf -o /dev/null "$BASE_URL/api/health"; then
    echo "No healthy backend at $BASE_URL. Start the stack first: docker compose up --build" >&2
    exit 1
fi

ADDRESS='{"fullName":"Test Shopper","street":"4700 Keele St","city":"Toronto","province":"ON","country":"Canada","postalCode":"M3J 1P3","phone":"416-555-0199"}'
CARD='{"cardHolder":"Test Shopper","cardNumber":"4111 1111 1111 1111","expiry":"12/30","cvv":"123"}'
person() { printf '"firstName":"Test","lastName":"Shopper","email":"%s","password":"%s"' "$1" "$PASSWORD"; }

echo "== Health and catalog (public)"
t "health"                  200 '"UP"'          GET /api/health
t "list categories"         200 '"itemCount"'   GET /api/categories
CATEGORY_ID=$(first_id)
t "list items"              200 '"content"'     GET '/api/items?page=0&size=5'
t "filter, search, sort"    200 '"content"'     GET '/api/items?category=guitars&q=guitar&sort=price_asc'
t "filter menu facets"      200 '"brands"'      GET '/api/items/facets?category=guitars'

echo "== Admin creates the product used below"
t "admin log in"            200 '"ADMIN"'       POST /api/auth/login "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}"
NEW_ITEM="{\"sku\":\"$SKU\",\"name\":\"API Test Item\",\"description\":\"Created by curl-tests.sh\",\"categoryId\":$CATEGORY_ID,\"brand\":\"Test\",\"model\":\"T-1\",\"price\":19.99,\"quantity\":20}"
t "add product"             201 "$SKU"          POST /api/admin/items "$NEW_ITEM"
ITEM=$(first_id)
t "adjust stock"            200 '"quantity":19' POST "/api/admin/items/$ITEM/stock" '{"change":-1,"note":"API test"}'
t "duplicate SKU"           409 SKU_TAKEN       POST /api/admin/items "$NEW_ITEM"
t "stock below zero"        400 VALIDATION_FAILED POST "/api/admin/items/$ITEM/stock" '{"change":-100}'
t "admin log out"           204 ''              POST /api/auth/logout

t "item detail"             200 "$SKU"          GET "/api/items/$ITEM"
t "price a guest cart"      200 '"itemCount":2' POST /api/cart/guest "{\"items\":[{\"itemId\":$ITEM,\"quantity\":2}]}"

echo "== Register and sign in"
t "register"                201 "$EMAIL"        POST /api/auth/register "{$(person "$EMAIL"),\"shippingAddress\":$ADDRESS,\"billingAddress\":$ADDRESS,\"paymentMethod\":$CARD}"
CUSTOMER=$(first_id)
t "log in"                  200 '"CUSTOMER"'    POST /api/auth/login "{\"email\":\"$EMAIL\",\"password\":\"$PASSWORD\"}"
t "who am I"                200 "$EMAIL"        GET /api/auth/me

echo "== Account"
t "get account"             200 '"1111"'        GET /api/account
t "update account"          200 '"Updated"'     PUT /api/account "{\"firstName\":\"Updated\",\"lastName\":\"Shopper\",\"shippingAddress\":$ADDRESS,\"billingAddress\":$ADDRESS}"

echo "== Cart"
t "get cart"                200 '"lines"'       GET /api/cart
t "add item"                200 '"itemCount":1' POST /api/cart/items "{\"itemId\":$ITEM,\"quantity\":1}"
t "change quantity"         200 '"itemCount":2' PUT "/api/cart/items/$ITEM" '{"quantity":2}'
t "remove item"             200 '"lines":[]'    DELETE "/api/cart/items/$ITEM"
t "check an empty cart"     409 CART_EMPTY      GET /api/cart/check
t "merge guest cart"        200 '"itemCount":1' POST /api/cart/merge "{\"items\":[{\"itemId\":$ITEM,\"quantity\":1}]}"
t "check stock"             200 '"enoughStock":true' GET /api/cart/check

echo "== Checkout and orders"
t "preview checkout"        200 '"total"'       GET /api/checkout

# The payment service denies every 3rd request, so keep ordering until we have
# seen both answers. Three or four tries are always enough.
ORDER=
DENIED=
for _ in 1 2 3 4 5 6; do
    send POST "$BASE_URL/api/cart/items" "{\"itemId\":$ITEM,\"quantity\":1}"
    send POST "$BASE_URL/api/checkout" '{}'
    if [ "$STATUS" = 201 ] && [ -z "$ORDER" ]; then
        check "checkout approved (saved details)" 201 '"PAID"'
        ORDER=$(first_id)
    elif [ "$STATUS" = 402 ] && [ -z "$DENIED" ]; then
        check "checkout denied" 402 'Credit Card Authorization Failed.'
        DENIED=yes
        t "cart kept after denial" 200 "\"itemId\":$ITEM" GET /api/cart
    elif [ "$STATUS" != 201 ] && [ "$STATUS" != 402 ]; then
        fail "checkout (got $STATUS)"
        break
    fi
    if [ -n "$ORDER" ] && [ -n "$DENIED" ]; then break; fi
done
if [ -z "$ORDER" ] || [ -z "$DENIED" ]; then fail "saw both an approved and a denied checkout"; fi

# One-off address and card. Either answer is correct, depending on the payment counter.
send POST "$BASE_URL/api/cart/items" "{\"itemId\":$ITEM,\"quantity\":1}"
send POST "$BASE_URL/api/checkout" "{\"shippingAddress\":$ADDRESS,\"paymentMethod\":$CARD}"
if [ "$STATUS" = 201 ] || [ "$STATUS" = 402 ]; then
    pass "checkout with temporary details"
else
    fail "checkout with temporary details (got $STATUS)"
fi

t "purchase history"        200 "\"id\":$ORDER" GET '/api/account/orders?page=0&size=20'
t "one order"               200 '"payment"'     GET "/api/account/orders/$ORDER"
t "unknown order"           404 NOT_FOUND       GET /api/account/orders/999999999
t "quantity above stock"    409 OUT_OF_STOCK    POST /api/cart/items "{\"itemId\":$ITEM,\"quantity\":99}"
t "zero quantity"           400 VALIDATION_FAILED POST /api/cart/items "{\"itemId\":$ITEM,\"quantity\":0}"
t "admin as customer"       403 FORBIDDEN       GET /api/admin/orders
t "log out"                 204 ''              POST /api/auth/logout

t "create account at checkout" 201 "$CHECKOUT_EMAIL" POST /api/checkout/register "{$(person "$CHECKOUT_EMAIL"),\"shippingAddress\":$ADDRESS,\"billingAddress\":$ADDRESS,\"items\":[{\"itemId\":$ITEM,\"quantity\":1}]}"
t "log out new account"     204 ''              POST /api/auth/logout

echo "== Admin"
t "admin log in again"      200 '"ADMIN"'       POST /api/auth/login "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}"
t "sales history"           200 '"content"'     GET '/api/admin/orders?page=0&size=10'
t "sales history filtered"  200 "\"id\":$ORDER" GET "/api/admin/orders?customerId=$CUSTOMER&itemId=$ITEM&from=2020-01-01&to=2099-12-31"
t "sales history bad date"  400 BAD_REQUEST     GET '/api/admin/orders?from=yesterday'
t "order detail"            200 "$EMAIL"        GET "/api/admin/orders/$ORDER"
t "search customers"        200 "$EMAIL"        GET "/api/admin/customers?q=$EMAIL"
t "get customer"            200 "$EMAIL"        GET "/api/admin/customers/$CUSTOMER"
t "update customer"         200 '"Edited"'      PUT "/api/admin/customers/$CUSTOMER" '{"firstName":"Admin","lastName":"Edited"}'
t "customer history"        200 "\"id\":$ORDER" GET "/api/admin/customers/$CUSTOMER/orders"
t "unknown customer"        404 NOT_FOUND       GET /api/admin/customers/999999999
t "admin log out again"     204 ''              POST /api/auth/logout

echo "== Signed out and bad input"
t "account signed out"      401 UNAUTHORIZED    GET /api/account
t "cart signed out"         401 UNAUTHORIZED    GET /api/cart
t "admin signed out"        401 UNAUTHORIZED    GET /api/admin/orders
t "wrong password"          401 INVALID_CREDENTIALS POST /api/auth/login "{\"email\":\"$EMAIL\",\"password\":\"wrong-password\"}"
t "register invalid fields" 400 VALIDATION_FAILED POST /api/auth/register '{"firstName":"","lastName":"X","email":"not-an-email","password":"short"}'
t "register taken email"    409 EMAIL_TAKEN     POST /api/auth/register "{$(person "$EMAIL")}"
t "malformed JSON"          400 BAD_REQUEST     POST /api/auth/login '{not json'
t "unknown item"            404 NOT_FOUND       GET /api/items/999999999
t "non-numeric item id"     400 BAD_REQUEST     GET /api/items/abc
t "unknown sort"            400 BAD_REQUEST     GET '/api/items?sort=random'

echo "== Payment service (port 8081)"
send POST "$PAYMENT_URL/payments/authorize" "${CARD%\}},\"amount\":59.99}"
check "authorize typed card"   200 '"approved"'
send POST "$PAYMENT_URL/payments/authorize" '{"cardHolder":"Sam Lee","token":"tok_demo_sam","amount":59.99}'
check "authorize saved token"  200 '"approved"'
send POST "$PAYMENT_URL/payments/authorize" '{"cardHolder":"","amount":0}'
check "authorize invalid"      400 VALIDATION_FAILED

echo
echo "$PASSED passed, $FAILED failed"
[ "$FAILED" -eq 0 ]
