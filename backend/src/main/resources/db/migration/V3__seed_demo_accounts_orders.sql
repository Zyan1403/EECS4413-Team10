-- T18: demo accounts and sample orders, so the admin pages have data in the demo.
--
-- Runs after V1__schema.sql (tables) and V2__seed.sql (categories and items).
-- Orders pick items by position in the catalog rather than by SKU, so this file keeps
-- working whatever products V2 seeds, as long as at least 12 items have 5+ in stock.
--
-- Demo sign-ins (test values for this app only; also listed in the README):
--   Admin     admin@zyansons.test   password: Admin@4413
--   Customers sam@zyansons.test, priya@zyansons.test, marcus@zyansons.test
--             password: Customer@4413
-- Passwords are stored as BCrypt hashes ($2a$, cost 10), never in plain text.

-- ============================================================================
-- Accounts
-- ============================================================================

INSERT INTO users (email, password_hash, first_name, last_name, phone, role) VALUES
    ('admin@zyansons.test',  '$2a$10$HQUgfMqpTHyAzOs2zMNEP.8vT6zf3VJoJTzFKF15gn6VkVhJiGhbm', 'Store', 'Admin', NULL,           'ADMIN'),
    ('sam@zyansons.test',    '$2a$10$N6FSCaRgVYQnUsK0UOwnvuPhoYsKtH2D352PJJBsCOyO7bWz9TunK', 'Sam',   'Lee',   '416-555-0101', 'CUSTOMER'),
    ('priya@zyansons.test',  '$2a$10$N6FSCaRgVYQnUsK0UOwnvuPhoYsKtH2D352PJJBsCOyO7bWz9TunK', 'Priya', 'Shah',  '647-555-0102', 'CUSTOMER'),
    ('marcus@zyansons.test', '$2a$10$N6FSCaRgVYQnUsK0UOwnvuPhoYsKtH2D352PJJBsCOyO7bWz9TunK', 'Marcus','Brown', '905-555-0103', 'CUSTOMER');

-- Each customer has a default shipping and a default billing address.
INSERT INTO addresses (user_id, kind, full_name, street, city, province, postal_code, phone, is_default)
SELECT u.id, a.kind, a.full_name, a.street, a.city, a.province, a.postal_code, a.phone, true
FROM (VALUES
    ('sam@zyansons.test',    'SHIPPING', 'Sam Lee',      '12 Maple Ave',      'Toronto',     'ON', 'M4B 1B3', '416-555-0101'),
    ('sam@zyansons.test',    'BILLING',  'Sam Lee',      '12 Maple Ave',      'Toronto',     'ON', 'M4B 1B3', '416-555-0101'),
    ('priya@zyansons.test',  'SHIPPING', 'Priya Shah',   '88 Keele St',       'North York',  'ON', 'M3J 1P3', '647-555-0102'),
    ('priya@zyansons.test',  'BILLING',  'Priya Shah',   '400 Bay St, Unit 9','Toronto',     'ON', 'M5H 2Y4', '647-555-0102'),
    ('marcus@zyansons.test', 'SHIPPING', 'Marcus Brown', '5 Lakeshore Rd',    'Mississauga', 'ON', 'L5H 1G2', '905-555-0103'),
    ('marcus@zyansons.test', 'BILLING',  'Marcus Brown', '5 Lakeshore Rd',    'Mississauga', 'ON', 'L5H 1G2', '905-555-0103')
) AS a (email, kind, full_name, street, city, province, postal_code, phone)
JOIN users u ON u.email = a.email;

-- One saved card each. Only the brand, last 4 digits and a mock token are stored.
INSERT INTO payment_methods (user_id, card_holder, card_brand, card_last4, exp_month, exp_year, token, billing_address_id, is_default)
SELECT u.id, c.card_holder, c.card_brand, c.card_last4, c.exp_month, c.exp_year, c.token, b.id, true
FROM (VALUES
    ('sam@zyansons.test',    'Sam Lee',      'VISA',       '4242', 8,  2029, 'tok_demo_sam'),
    ('priya@zyansons.test',  'Priya Shah',   'MASTERCARD', '4444', 3,  2028, 'tok_demo_priya'),
    ('marcus@zyansons.test', 'Marcus Brown', 'AMEX',       '0005', 11, 2030, 'tok_demo_marcus')
) AS c (email, card_holder, card_brand, card_last4, exp_month, exp_year, token)
JOIN users u ON u.email = c.email
JOIN addresses b ON b.user_id = u.id AND b.kind = 'BILLING' AND b.is_default;

-- ============================================================================
-- Sample orders
-- ============================================================================
-- seed_order(email, days_ago, lines) places one PAID order the way checkout does:
-- it copies the default address and card into the order, copies each item's name and
-- price into order_items, reduces stock, and writes a SALE row to inventory_log.
-- Each line is {position in catalog (0 = first item), quantity}.

CREATE FUNCTION pg_temp.seed_order(p_email TEXT, p_days_ago INT, p_lines INT[][])
RETURNS VOID AS $$
DECLARE
    v_user_id   BIGINT;
    v_addr      addresses%ROWTYPE;
    v_card      payment_methods%ROWTYPE;
    v_when      TIMESTAMPTZ := now() - make_interval(days => p_days_ago);
    v_line      INT[];
    v_item_ids  BIGINT[] := '{}';
    v_qtys      INT[]    := '{}';
    v_item      items%ROWTYPE;
    v_subtotal  NUMERIC(10,2) := 0;
    v_tax       NUMERIC(10,2);
    v_order_id  BIGINT;
    v_after     INT;
BEGIN
    SELECT id INTO STRICT v_user_id FROM users WHERE email = p_email;
    SELECT * INTO STRICT v_addr FROM addresses
        WHERE user_id = v_user_id AND kind = 'SHIPPING' AND is_default;
    SELECT * INTO STRICT v_card FROM payment_methods
        WHERE user_id = v_user_id AND is_default;

    -- Pick the items first, so stock changes below can't shift which item a line means.
    FOREACH v_line SLICE 1 IN ARRAY p_lines LOOP
        SELECT * INTO STRICT v_item FROM items
            WHERE active AND quantity >= 5
            ORDER BY id OFFSET v_line[1] LIMIT 1;
        v_item_ids := v_item_ids || v_item.id;
        v_qtys     := v_qtys || v_line[2];
        v_subtotal := v_subtotal + v_item.price * v_line[2];
    END LOOP;

    v_tax := round(v_subtotal * 0.13, 2);  -- Ontario HST

    INSERT INTO orders (user_id, status, subtotal, tax, shipping_cost, total,
                        ship_full_name, ship_street, ship_city, ship_province,
                        ship_country, ship_postal_code, ship_phone,
                        card_brand, card_last4, payment_reference, created_at)
    VALUES (v_user_id, 'PAID', v_subtotal, v_tax, 0, v_subtotal + v_tax,
            v_addr.full_name, v_addr.street, v_addr.city, v_addr.province,
            v_addr.country, v_addr.postal_code, v_addr.phone,
            v_card.card_brand, v_card.card_last4, 'demo-approval', v_when)
    RETURNING id INTO v_order_id;

    FOR i IN 1 .. array_length(v_item_ids, 1) LOOP
        SELECT * INTO STRICT v_item FROM items WHERE id = v_item_ids[i];

        INSERT INTO order_items (order_id, item_id, item_name, unit_price, quantity)
        VALUES (v_order_id, v_item.id, v_item.name, v_item.price, v_qtys[i]);

        UPDATE items SET quantity = quantity - v_qtys[i], updated_at = now()
        WHERE id = v_item.id
        RETURNING quantity INTO v_after;

        INSERT INTO inventory_log (item_id, change, quantity_after, reason, order_id, created_at)
        VALUES (v_item.id, -v_qtys[i], v_after, 'SALE', v_order_id, v_when);
    END LOOP;
END;
$$ LANGUAGE plpgsql;

-- 10 orders over the last month, spread across customers and products,
-- so sales history has something to filter by customer, product and date.
SELECT pg_temp.seed_order('sam@zyansons.test',    28, ARRAY[[0, 1], [7, 2]]);
SELECT pg_temp.seed_order('priya@zyansons.test',  24, ARRAY[[3, 1]]);
SELECT pg_temp.seed_order('marcus@zyansons.test', 21, ARRAY[[5, 1], [11, 1], [9, 3]]);
SELECT pg_temp.seed_order('sam@zyansons.test',    17, ARRAY[[2, 1]]);
SELECT pg_temp.seed_order('priya@zyansons.test',  14, ARRAY[[0, 1], [6, 1]]);
SELECT pg_temp.seed_order('marcus@zyansons.test', 10, ARRAY[[8, 2]]);
SELECT pg_temp.seed_order('priya@zyansons.test',   7, ARRAY[[4, 1], [10, 1]]);
SELECT pg_temp.seed_order('sam@zyansons.test',     4, ARRAY[[1, 1]]);
SELECT pg_temp.seed_order('marcus@zyansons.test',  2, ARRAY[[3, 1], [7, 1]]);
SELECT pg_temp.seed_order('sam@zyansons.test',     1, ARRAY[[6, 2]]);

DROP FUNCTION pg_temp.seed_order(TEXT, INT, INT[][]);
