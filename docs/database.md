# Database design

The e-store's PostgreSQL 16 schema: what each table holds, how they relate, and why. The SQL is in [`schema.sql`](schema.sql). Requirement IDs (C01, A10, B04…) refer to [`requirements.md`](requirements.md).

## ER diagram

GitHub draws this diagram automatically. To export it as an image for the report, paste the code block into [mermaid.live](https://mermaid.live).

```mermaid
erDiagram
    users ||--o{ addresses : "saves"
    users ||--o{ payment_methods : "saves"
    addresses |o--o{ payment_methods : "bills to"
    users ||--o{ cart_items : "has in cart"
    users ||--o{ wishlist_items : "wishes for"
    users ||--o{ orders : "places"
    users ||--o{ reviews : "writes"
    users |o--o{ inventory_log : "changes stock (admin)"
    categories |o--o{ categories : "parent of"
    categories ||--o{ items : "contains"
    items ||--o{ cart_items : "in"
    items ||--o{ wishlist_items : "in"
    items ||--o{ order_items : "sold as"
    items ||--o{ inventory_log : "stock history"
    items ||--o{ reviews : "reviewed in"
    orders ||--|{ order_items : "contains"
    orders |o--o{ inventory_log : "causes (SALE)"

    users {
        bigint id PK
        varchar email UK "case-insensitive"
        varchar password_hash "BCrypt"
        varchar first_name
        varchar last_name
        varchar phone
        varchar role "CUSTOMER or ADMIN"
        timestamptz created_at
        timestamptz updated_at
    }
    addresses {
        bigint id PK
        bigint user_id FK
        varchar kind "SHIPPING or BILLING"
        varchar full_name
        varchar street
        varchar city
        varchar province
        varchar country
        varchar postal_code
        varchar phone
        boolean is_default "one per user and kind"
        timestamptz created_at
    }
    payment_methods {
        bigint id PK
        bigint user_id FK
        varchar card_holder
        varchar card_brand
        char card_last4 "never the full number"
        smallint exp_month
        smallint exp_year
        varchar token "mock"
        bigint billing_address_id FK
        boolean is_default "one per user"
        timestamptz created_at
    }
    categories {
        bigint id PK
        bigint parent_id FK "null = store section"
        varchar name
        varchar slug UK
        int sort_order
    }
    items {
        bigint id PK
        varchar sku UK "names the image file"
        varchar name
        text description
        bigint category_id FK
        varchar brand
        varchar model
        numeric price "10,2"
        int quantity "stock, never below 0"
        varchar image_url
        boolean active
        timestamptz created_at
        timestamptz updated_at
    }
    cart_items {
        bigint user_id PK, FK
        bigint item_id PK, FK
        int quantity "at least 1"
        timestamptz added_at
    }
    wishlist_items {
        bigint user_id PK, FK
        bigint item_id PK, FK
        timestamptz added_at
    }
    orders {
        bigint id PK
        bigint user_id FK
        varchar status "PAID, PAYMENT_DENIED, CANCELLED"
        numeric subtotal
        numeric tax
        numeric shipping_cost
        numeric total "= subtotal + tax + shipping"
        varchar ship_full_name "copied address"
        varchar ship_street
        varchar ship_city
        varchar ship_province
        varchar ship_country
        varchar ship_postal_code
        varchar ship_phone
        varchar card_brand "copied"
        char card_last4 "copied"
        varchar payment_reference
        timestamptz created_at
    }
    order_items {
        bigint id PK
        bigint order_id FK
        bigint item_id FK
        varchar item_name "copied"
        numeric unit_price "copied"
        int quantity
    }
    inventory_log {
        bigint id PK
        bigint item_id FK
        int change "+ added, - removed"
        int quantity_after
        varchar reason "INITIAL, RESTOCK, ADJUSTMENT, SALE"
        bigint order_id FK "for SALE"
        bigint changed_by FK "admin"
        varchar note
        timestamptz created_at
    }
    reviews {
        bigint id PK
        bigint item_id FK
        bigint user_id FK
        smallint rating "1 to 5"
        varchar title
        text body
        timestamptz created_at
    }
```

## Tables

| Table | One row is | Requirements it supports |
| --- | --- | --- |
| `users` | A customer or an admin (`role`) | C01, C04–C07, A06–A08, B10 |
| `addresses` | A saved shipping or billing address | C03, C07, C34, A08 |
| `payment_methods` | A saved card: brand, last 4 digits, expiry, mock token | C02, C07, C33, A08 |
| `categories` | A store section, e.g. Guitars, or a subcategory, e.g. Ukuleles | C11, C21, B18 |
| `items` | A product and its current stock | C09–C20, C29, A09, A11, A12 |
| `cart_items` | One product in a signed-in user's cart | C22–C27, B04 |
| `wishlist_items` | One product on a user's wish list | B05 |
| `orders` | One completed checkout, with the address and card used | C39, C42, C08, A01–A05 |
| `order_items` | One product line in an order, at the price paid | C40, A03, A05 |
| `inventory_log` | One change to an item's stock, and why | A10, A11, C40 |
| `reviews` | One customer's star rating and review of an item | B06 |

## Design decisions

**One `users` table with a role.** Customers and admins sign in the same way, so they share a table. `role` is `CUSTOMER` or `ADMIN`, and Spring Security checks it on admin routes. Emails are unique regardless of case.

**Addresses and cards are separate tables.** The spec's sample gives each customer exactly one address. We let a user save several, with one default shipping address, one default billing address and one default card. Checkout pre-loads the defaults (C33, C34). Partial unique indexes enforce "at most one default".

**No card numbers in the database.** `payment_methods` keeps only the brand, last 4 digits, expiry and a mock token from the payment service. The full number goes to the payment service at checkout and is never stored, and neither is the CVV.

**Categories are a two-level tree.** The 8 shop-floor sections are rows with no parent. Subcategories such as Ukuleles point to their section with `parent_id`. To filter by a section, match items whose category is the section or one of its children. `sort_order` sets the order of sections in menus.

**Brand and model are columns, not tables.** Filter menus get their options with `SELECT DISTINCT brand FROM items`. A separate `brands` table would add a join to every catalog query without supporting any extra requirement.

**Items are hidden, never deleted.** Past orders point to their items, so a foreign key stops an item that has been sold from being deleted. Admins set `active = false` instead, and the catalog only lists active items.

**Orders copy what they need.** The customer may check out with a temporary address or card (C36), or edit their saved ones later. So `orders` stores its own copy of the shipping address and the card's brand and last 4 digits. `order_items` copies the item's name and price at the time of purchase. Purchase history and sales history then always show what was actually charged.

**Only approved payments create a `PAID` order.** Checkout runs in one database transaction:

1. Check every cart line against stock, and reject the order if any line asks for more than is left (C29).
2. Call the payment service. If it denies the payment, nothing is written, the user sees "Credit Card Authorization Failed." and can try again (C43, C44).
3. If it approves, then in the same transaction: insert the order and its lines, reduce stock with `UPDATE items SET quantity = quantity - ? WHERE id = ? AND quantity >= ?` so two shoppers can't buy the last unit, write a `SALE` row to `inventory_log` for each line, and empty the cart (C39–C42).

The `PAYMENT_DENIED` status is there for the bonus "admin approves rejected payments" (B15). If we build that, denied attempts are saved with that status and left out of the customer's purchase history.

**Every stock change is logged.** `items.quantity` is the current level, and `inventory_log` records how it got there: the item's initial stock, admin restocks and adjustments, and sales. This is the admin's inventory history (A10). The log row is always written in the same transaction as the stock update.

**Signed-in carts live in the database; guest carts live in the browser.** The spec requires the cart to work logged out (C22–C27). The frontend keeps a guest cart in `localStorage`. When the user signs in or creates an account at checkout, the guest cart is merged into `cart_items` (C32). Because `cart_items` is stored per user, the cart is also kept after logging out and back in (B04).

**Database rules back up the Java checks.** The service layer validates input first and returns friendly errors. The database still enforces the same rules with `CHECK`, `UNIQUE` and foreign keys, so a bug can't save negative stock, a 6-star review or an order whose total doesn't add up.

**Types.** IDs are `BIGINT GENERATED ALWAYS AS IDENTITY`, the modern form of `SERIAL`. Money is `NUMERIC(10,2)`, mapped to `BigDecimal` in Java. Times are `TIMESTAMPTZ`. Fixed value sets use `VARCHAR` + `CHECK` rather than Postgres `ENUM` types, because a `CHECK` is easier to change in a later migration.

## Changes from the spec's sample schema

| Sample schema | Our schema | Why |
| --- | --- | --- |
| `Item.price INT` | `NUMERIC(10,2)` | Prices have cents |
| `Item.description VARCHAR(60)` | `TEXT` | 60 characters is too short for a product description |
| `Item.category VARCHAR` | `category_id` → `categories` | Fixed list of sections and subcategories; no typos |
| `Item.itemID VARCHAR` | `id BIGINT` + unique `sku` | Numeric key for joins; SKU kept as the business code and image name |
| No model or image | `model`, `image_url` | Filter by model (C13); every item has an image (C10) |
| `Customer` with one `addressID` | `users` + many `addresses` | Separate shipping and billing addresses, plus temporary ones at checkout |
| No login or card fields | `email`, `password_hash`, `role`; `payment_methods` | Sign-in, admins, and saved cards stored safely |
| `PO`: one item per order | `orders` + `order_items` | An order can contain many products |
| `PO.customerID VARCHAR` → `Customer(id) INT` | Matching `BIGINT` foreign keys | The sample's foreign key types don't match |
| `PO.itemID` → `Item(id)` | `order_items.item_id` → `items(id)` | The sample references a column that doesn't exist |
| `dateOfPurchase VARCHAR(20)` | `created_at TIMESTAMPTZ` | Date filters and sorting need a real date type (A04) |
| No stock history | `inventory_log` | Admin inventory history (A10) |
| No cart, wish list or reviews | `cart_items`, `wishlist_items`, `reviews` | Cart kept across logins and bonus features (B04–B06) |

## Notes for other tasks

- **Migration:** copy `schema.sql` into `backend/src/main/resources/db/migration/V1__schema.sql` and add Flyway to `pom.xml`. Put the seed data in `V2__seed.sql`, and give every seeded item an `INITIAL` row in `inventory_log`.
- **Catalog code:** `items.category` (text) becomes `category_id`. `JdbcItemDao` should join `categories` and return the category name. The `Item` record can keep `String category`, or also gain `categoryId`. The tests and the example slice need updating to match.
- **Sorting:** whitelist the sort columns in the DAO (`price`, `lower(name)`). Never put the request's sort value into SQL.
- **Search (C14):** `name ILIKE ? OR description ILIKE ? OR brand ILIKE ? OR model ILIKE ?` is enough for about 30–100 items. No full-text index is needed.
- **Updating `updated_at`:** there are no triggers. DAOs set `updated_at = now()` in their `UPDATE` statements.
