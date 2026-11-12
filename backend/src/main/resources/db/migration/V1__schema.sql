-- ZyansSmallDIHH e-store: database schema (PostgreSQL 16).
--
-- Design notes and the ER diagram are in docs/database.md. This file is the reviewed
-- design. It is also the Flyway migration V1 (copied from docs/schema.sql, kept in sync):
-- backend/src/main/resources/db/migration/V1__schema.sql. Seed data goes in V2__seed.sql.
--
-- Conventions:
--   * Table names are plural snake_case; every table has a surrogate "id" primary key,
--     except pure link tables (cart_items, wishlist_items), keyed by (user_id, item_id).
--   * IDs are BIGINT identity columns (Postgres' standard replacement for SERIAL).
--   * Money is NUMERIC(10,2), never a float. Times are TIMESTAMPTZ (stored in UTC).
--   * Fixed sets of values (role, order status, ...) are TEXT + CHECK, which is easier
--     to change in a later migration than a Postgres ENUM type.
--   * Card numbers are never stored: only the brand, last 4 digits and a mock token.

-- ============================================================================
-- Identity: users, their saved addresses and saved cards
-- ============================================================================

-- Customers and administrators share one table; "role" tells them apart.
CREATE TABLE users (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email          VARCHAR(255) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,           -- BCrypt hash, never the password
    first_name     VARCHAR(100) NOT NULL,
    last_name      VARCHAR(100) NOT NULL,
    phone          VARCHAR(20),
    role           VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER'
                   CHECK (role IN ('CUSTOMER', 'ADMIN')),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);
-- Emails are unique regardless of case: "Sam@x.com" and "sam@x.com" are one account.
CREATE UNIQUE INDEX users_email_unique ON users (lower(email));

-- A user can save several addresses. "kind" says what each is for, and at most one
-- address of each kind is the default that checkout pre-loads.
CREATE TABLE addresses (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    kind         VARCHAR(10)  NOT NULL CHECK (kind IN ('SHIPPING', 'BILLING')),
    full_name    VARCHAR(200) NOT NULL,             -- who the parcel/bill is addressed to
    street       VARCHAR(200) NOT NULL,
    city         VARCHAR(100) NOT NULL,
    province     VARCHAR(50)  NOT NULL,
    country      VARCHAR(50)  NOT NULL DEFAULT 'Canada',
    postal_code  VARCHAR(20)  NOT NULL,
    phone        VARCHAR(20),
    is_default   BOOLEAN      NOT NULL DEFAULT false,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX addresses_user_idx ON addresses (user_id);
CREATE UNIQUE INDEX addresses_one_default_per_kind
    ON addresses (user_id, kind) WHERE is_default;

-- Saved credit cards. Only what is safe to show is kept: never the full number or CVV.
CREATE TABLE payment_methods (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id             BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    card_holder         VARCHAR(200) NOT NULL,
    card_brand          VARCHAR(20)  NOT NULL,      -- e.g. VISA, MASTERCARD, AMEX
    card_last4          CHAR(4)      NOT NULL CHECK (card_last4 ~ '^[0-9]{4}$'),
    exp_month           SMALLINT     NOT NULL CHECK (exp_month BETWEEN 1 AND 12),
    exp_year            SMALLINT     NOT NULL CHECK (exp_year BETWEEN 2000 AND 2100),
    token               VARCHAR(100) NOT NULL,      -- mock token issued by the payment service
    billing_address_id  BIGINT       REFERENCES addresses (id) ON DELETE SET NULL,
    is_default          BOOLEAN      NOT NULL DEFAULT false,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX payment_methods_user_idx ON payment_methods (user_id);
CREATE UNIQUE INDEX payment_methods_one_default
    ON payment_methods (user_id) WHERE is_default;

-- ============================================================================
-- Catalog: categories and items
-- ============================================================================

-- Two levels: the 8 store sections (parent_id IS NULL), e.g. "Guitars", and
-- subcategories under them (parent_id set), e.g. "Ukuleles" under Guitars.
CREATE TABLE categories (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    parent_id   BIGINT       REFERENCES categories (id) ON DELETE RESTRICT,
    name        VARCHAR(60)  NOT NULL,
    slug        VARCHAR(60)  NOT NULL UNIQUE,       -- URL-safe name, e.g. "keys-pianos"
    sort_order  INT          NOT NULL DEFAULT 0,    -- display order on the shop floor/menus
    CHECK (parent_id IS NULL OR parent_id <> id)
);
CREATE INDEX categories_parent_idx ON categories (parent_id);

-- One row per product. "quantity" is the live stock level; every change to it is
-- also written to inventory_log so the admin can see the history.
CREATE TABLE items (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku          VARCHAR(20)   NOT NULL UNIQUE,     -- also names the image file
    name         VARCHAR(120)  NOT NULL,
    description  TEXT          NOT NULL,
    category_id  BIGINT        NOT NULL REFERENCES categories (id) ON DELETE RESTRICT,
    brand        VARCHAR(60)   NOT NULL,
    model        VARCHAR(60),
    price        NUMERIC(10,2) NOT NULL CHECK (price >= 0),
    quantity     INT           NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    image_url    VARCHAR(255)  NOT NULL,
    active       BOOLEAN       NOT NULL DEFAULT true,  -- false = hidden from the catalog
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT now()
);
-- Indexes for the catalog filters and sorts.
CREATE INDEX items_category_idx ON items (category_id);
CREATE INDEX items_brand_idx    ON items (brand);
CREATE INDEX items_price_idx    ON items (price);
CREATE INDEX items_name_idx     ON items (lower(name));

-- ============================================================================
-- Shopping: cart and wish list (signed-in users)
-- ============================================================================

-- A signed-in user's cart, kept across logins. A guest's cart lives in the browser
-- and is merged into this table when they sign in (see docs/database.md).
CREATE TABLE cart_items (
    user_id   BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    item_id   BIGINT      NOT NULL REFERENCES items (id) ON DELETE CASCADE,
    quantity  INT         NOT NULL CHECK (quantity > 0),
    added_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, item_id)
);

CREATE TABLE wishlist_items (
    user_id   BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    item_id   BIGINT      NOT NULL REFERENCES items (id) ON DELETE CASCADE,
    added_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, item_id)
);

-- ============================================================================
-- Ordering: orders and their lines
-- ============================================================================

-- One row per checkout. Shipping address and card details are COPIED here, not
-- linked, because the customer may use a temporary address/card, or later edit or
-- delete their saved ones, and the order must still show what was used.
CREATE TABLE orders (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id             BIGINT        NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    status              VARCHAR(20)   NOT NULL DEFAULT 'PAID'
                        CHECK (status IN ('PAID', 'PAYMENT_DENIED', 'CANCELLED')),
    subtotal            NUMERIC(10,2) NOT NULL CHECK (subtotal >= 0),
    tax                 NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (tax >= 0),
    shipping_cost       NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (shipping_cost >= 0),
    total               NUMERIC(10,2) NOT NULL CHECK (total >= 0),
    -- shipping address snapshot
    ship_full_name      VARCHAR(200)  NOT NULL,
    ship_street         VARCHAR(200)  NOT NULL,
    ship_city           VARCHAR(100)  NOT NULL,
    ship_province       VARCHAR(50)   NOT NULL,
    ship_country        VARCHAR(50)   NOT NULL,
    ship_postal_code    VARCHAR(20)   NOT NULL,
    ship_phone          VARCHAR(20),
    -- payment snapshot (safe parts only)
    card_brand          VARCHAR(20)   NOT NULL,
    card_last4          CHAR(4)       NOT NULL,
    payment_reference   VARCHAR(100),               -- approval id from the payment service
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CHECK (total = subtotal + tax + shipping_cost)
);
-- Indexes for the admin sales-history filters (customer, date).
CREATE INDEX orders_user_idx    ON orders (user_id);
CREATE INDEX orders_created_idx ON orders (created_at);

-- One row per product in an order. Price and name are copied at purchase time so
-- later price changes or renames don't rewrite past orders.
CREATE TABLE order_items (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id    BIGINT        NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    item_id     BIGINT        NOT NULL REFERENCES items (id) ON DELETE RESTRICT,
    item_name   VARCHAR(120)  NOT NULL,
    unit_price  NUMERIC(10,2) NOT NULL CHECK (unit_price >= 0),
    quantity    INT           NOT NULL CHECK (quantity > 0),
    UNIQUE (order_id, item_id)
);
-- Index for the admin sales-history filter by product.
CREATE INDEX order_items_item_idx ON order_items (item_id);

-- ============================================================================
-- Admin: inventory history
-- ============================================================================

-- Every stock change, written in the same transaction as the UPDATE to items.quantity.
-- change > 0 adds stock, change < 0 removes it; quantity_after is the new level.
CREATE TABLE inventory_log (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    item_id         BIGINT      NOT NULL REFERENCES items (id) ON DELETE CASCADE,
    change          INT         NOT NULL CHECK (change <> 0),
    quantity_after  INT         NOT NULL CHECK (quantity_after >= 0),
    reason          VARCHAR(20) NOT NULL
                    CHECK (reason IN ('INITIAL', 'RESTOCK', 'ADJUSTMENT', 'SALE')),
    order_id        BIGINT      REFERENCES orders (id) ON DELETE SET NULL,  -- set for SALE
    changed_by      BIGINT      REFERENCES users (id) ON DELETE SET NULL,   -- admin, if any
    note            VARCHAR(255),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (reason <> 'SALE' OR change < 0)
);
CREATE INDEX inventory_log_item_idx ON inventory_log (item_id, created_at);

-- ============================================================================
-- Bonus: reviews
-- ============================================================================

-- One review per customer per item, rated 1 to 5 stars.
CREATE TABLE reviews (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    item_id     BIGINT       NOT NULL REFERENCES items (id) ON DELETE CASCADE,
    user_id     BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    rating      SMALLINT     NOT NULL CHECK (rating BETWEEN 1 AND 5),
    title       VARCHAR(120),
    body        TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (item_id, user_id)
);
CREATE INDEX reviews_item_idx ON reviews (item_id);
