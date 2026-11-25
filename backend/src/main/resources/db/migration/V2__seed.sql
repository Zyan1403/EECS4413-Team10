-- V2__seed.sql: catalog seed data (6 sections, 33 items)
--
-- Runs after V1__schema.sql (tables) and before V3__seed_demo_accounts_orders.sql,
-- which places sample orders against these items.
--
-- Items belong to a category by category_id. The 6 sections below are the sections of the
-- shop-floor design (frontend/src/shopfloor): the hotspots link to /catalog?category=<slug>
-- and the API filters by the same slug (?category=keys).
-- Images: backend/src/main/resources/static/images/<SKU>.jpg, served at /images/<SKU>.jpg.
-- Sources and licences: docs/image-sources.md.
--
-- Low stock on purpose (for the "almost gone" bonus): GTR-002, BAS-004, KEY-003, KEY-004,
-- DRM-003, DRM-005, AMP-004, PED-003, ACC-004
-- Out of stock: GTR-005
-- Prices are in CAD and are realistic placeholders, not live retail prices.

-- ============================================================================
-- Categories: the 6 sections of the shop floor, in display order
-- ============================================================================

INSERT INTO categories (name, slug, sort_order) VALUES
    ('Guitars',              'guitars',     1),
    ('Basses',               'basses',      2),
    ('Keys & Pianos',        'keys',        3),
    ('Drums',                'drums',       4),
    ('Amps',                 'amps',        5),
    ('Pedals & Accessories', 'accessories', 6);

-- ============================================================================
-- Items: category looked up by slug; inserted in list order so ids follow it
-- (V3 picks its sample-order items by position in id order)
-- ============================================================================

INSERT INTO items (sku, name, description, category_id, brand, model, price, quantity, image_url)
SELECT v.sku, v.name, v.description, c.id, v.brand, v.model, v.price, v.quantity,
       '/images/' || v.sku || '.jpg'
FROM (VALUES

-- ---- Guitars -------------------------------------------------------------------------------
(1,  'GTR-001', 'Fender Player II Stratocaster', 'Alder-body Strat with three single-coil pickups, a modern C neck and a two-point tremolo. A versatile workhorse for blues, pop and rock.', 'guitars', 'Fender', 'Player II Stratocaster', 1199.99, 12),
(2,  'GTR-002', 'Gibson Les Paul Standard 50s', 'Mahogany body with a maple top, a chunky 50s-style neck and Burstbucker humbuckers for thick, warm sustain.', 'guitars', 'Gibson', 'Les Paul Standard 50s', 3699.00, 3),
(3,  'GTR-003', 'Yamaha FG800 Acoustic Guitar', 'Solid spruce top dreadnought with nato back and sides. Bright, balanced tone at a beginner-friendly price.', 'guitars', 'Yamaha', 'FG800', 279.99, 25),
(4,  'GTR-004', 'Taylor 214ce Acoustic-Electric', 'Grand Auditorium cutaway with a solid Sitka spruce top and Taylor ES2 electronics for stage-ready amplified sound.', 'guitars', 'Taylor', '214ce', 1849.00, 6),
(5,  'GTR-005', 'Epiphone SG Standard', 'Lightweight mahogany double-cut with twin humbuckers and fast upper-fret access. Classic rock bite.', 'guitars', 'Epiphone', 'SG Standard', 699.00, 0),

-- ---- Basses --------------------------------------------------------------------------------
(6,  'BAS-001', 'Fender Player II Precision Bass', 'The classic P-Bass growl from a split single-coil pickup, with an alder body and a comfortable modern neck.', 'basses', 'Fender', 'Player II Precision Bass', 1249.99, 8),
(7,  'BAS-002', 'Ibanez SR300E Bass', 'Slim, fast SR neck with active three-band EQ and a Power Tap switch for a wide range of modern tones.', 'basses', 'Ibanez', 'SR300E', 549.99, 14),
(8,  'BAS-003', 'Yamaha TRBX174 Bass', 'Solid, affordable four-string with a P/J pickup combination. A dependable first bass.', 'basses', 'Yamaha', 'TRBX174', 329.99, 18),
(9,  'BAS-004', 'Music Man StingRay Special', 'Iconic humbucker punch with a lighter body, roasted maple neck and an 18-volt active preamp.', 'basses', 'Ernie Ball Music Man', 'StingRay Special', 3899.00, 2),
(10, 'BAS-005', 'Squier Classic Vibe 60s Jazz Bass', 'Vintage-voiced dual single-coil Jazz Bass with a slim neck and a nitro-finished headstock.', 'basses', 'Squier', 'Classic Vibe 60s Jazz Bass', 629.99, 9),

-- ---- Keys & Pianos -------------------------------------------------------------------------
(11, 'KEY-001', 'Yamaha P-145 Digital Piano', '88 weighted keys with Graded Hammer Compact action and a compact, portable body. Ideal for home practice.', 'keys', 'Yamaha', 'P-145', 649.99, 15),
(12, 'KEY-002', 'Roland FP-30X Digital Piano', 'SuperNATURAL piano engine, PHA-4 hammer action and Bluetooth audio and MIDI in a slim portable case.', 'keys', 'Roland', 'FP-30X', 899.99, 10),
(13, 'KEY-003', 'Korg minilogue xd Synthesizer', 'Four-voice analog polysynth with a digital multi-engine, effects and a 16-step sequencer.', 'keys', 'Korg', 'minilogue xd', 849.99, 4),
(14, 'KEY-004', 'Nord Stage 4 88', 'Flagship stage keyboard with fully weighted triple-sensor keys and independent piano, organ and synth sections.', 'keys', 'Nord', 'Stage 4 88', 6999.00, 1),
(15, 'KEY-005', 'Casio CT-S1 Portable Keyboard', '61 touch-sensitive keys, lightweight build and battery power. Great for beginners and couch practice.', 'keys', 'Casio', 'CT-S1', 279.99, 20),

-- ---- Drums -----------------------------------------------------------------------------------
(16, 'DRM-001', 'Pearl Roadshow 5-Piece Drum Kit', 'Complete starter kit with shells, hardware, cymbals and throne included. Everything you need to start playing.', 'drums', 'Pearl', 'Roadshow', 849.99, 5),
(17, 'DRM-002', 'Roland TD-07KV V-Drums', 'Electronic kit with mesh-head pads, a Bluetooth-enabled sound module and quiet practice for apartments.', 'drums', 'Roland', 'TD-07KV', 1399.99, 7),
(18, 'DRM-003', 'Zildjian A Custom Cymbal Pack', 'Brilliant-finish hi-hats, crash and ride with a bright, cutting modern sound.', 'drums', 'Zildjian', 'A Custom Box Set', 1199.00, 3),
(19, 'DRM-004', 'Meinl Headliner Cajon', 'Rubberwood box drum with built-in snare wires. Portable percussion for acoustic sets.', 'drums', 'Meinl', 'Headliner Cajon', 139.99, 16),
(20, 'DRM-005', 'Ludwig Supraphonic Snare Drum', 'Seamless chrome-over-brass shell with a crisp, articulate crack heard on countless records.', 'drums', 'Ludwig', 'Supraphonic LM402', 899.00, 4),

-- ---- Amps (heads, cabinets & combos) -------------------------------------------------------
(21, 'AMP-001', 'Boss Katana-50 MkII Amplifier', '50-watt modelling combo with five amp characters, built-in effects and a headphone output.', 'amps', 'Boss', 'Katana-50 MkII', 399.99, 14),
(22, 'AMP-002', 'Fender Blues Junior IV', '15-watt all-tube combo with spring reverb and a fat switch. Gig-ready classic tone.', 'amps', 'Fender', 'Blues Junior IV', 999.99, 6),
(23, 'AMP-003', 'Marshall DSL20HR Amp Head', '20-watt all-tube head with two channels, a classic Marshall crunch and a low-power mode for home playing.', 'amps', 'Marshall', 'DSL20HR', 899.99, 5),
(24, 'AMP-004', 'Orange PPC112 Speaker Cabinet', 'Closed-back 1x12 cabinet with a Celestion Vintage 30 speaker. Pairs with any small tube head.', 'amps', 'Orange', 'PPC112', 449.99, 3),
(25, 'AMP-005', 'Fender Rumble 40 Bass Combo', '40-watt bass combo with a 10-inch speaker, overdrive circuit and contour switches for practice and small gigs.', 'amps', 'Fender', 'Rumble 40', 379.99, 11),

-- ---- Pedals & Accessories (effects, strings, picks & cables) -------------------------------
(26, 'PED-001', 'Boss DS-1 Distortion Pedal', 'The legendary orange distortion box. Simple tone, level and distortion controls.', 'accessories', 'Boss', 'DS-1', 89.99, 30),
(27, 'PED-002', 'Electro-Harmonix Big Muff Pi', 'Thick, sustaining fuzz that has defined rock guitar tone for decades.', 'accessories', 'Electro-Harmonix', 'Big Muff Pi', 129.99, 18),
(28, 'PED-003', 'Ibanez TS9 Tube Screamer', 'Mid-boosted overdrive that tightens and pushes any tube amp.', 'accessories', 'Ibanez', 'TS9', 169.99, 2),
(29, 'ACC-001', 'Ernie Ball Regular Slinky Strings', 'Nickel-wound electric guitar strings, gauges 10-46. The most popular set in the world.', 'accessories', 'Ernie Ball', 'Regular Slinky 2221', 9.99, 120),
(30, 'ACC-002', 'Snark SN-5 Clip-On Tuner', 'Headstock tuner with a full-colour rotating display for guitar, bass and violin.', 'accessories', 'Snark', 'SN-5', 29.99, 45),
(31, 'ACC-003', 'Dunlop Tortex Standard Picks (12-Pack)', 'Matte-grip picks in 0.73 mm. Durable with a bright attack.', 'accessories', 'Dunlop', 'Tortex Standard 418P', 7.99, 200),
(32, 'ACC-004', 'Mogami Gold Instrument Cable 10 ft', 'Studio-grade cable with gold-plated plugs and very low noise. Lifetime warranty.', 'accessories', 'Mogami', 'Gold Instrument 10', 69.99, 3),
(33, 'ACC-005', 'Hercules GS414B Guitar Stand', 'Auto-grip stand that locks the neck in place and folds flat for travel.', 'accessories', 'Hercules', 'GS414B', 49.99, 22)

) AS v (ord, sku, name, description, cat_slug, brand, model, price, quantity)
JOIN categories c ON c.slug = v.cat_slug
ORDER BY v.ord;

-- ============================================================================
-- Inventory history: an INITIAL row for each item's opening stock (A10)
-- ============================================================================
-- inventory_log.change must not be 0, so the out-of-stock item (GTR-005) has no row.

INSERT INTO inventory_log (item_id, change, quantity_after, reason, note)
SELECT id, quantity, quantity, 'INITIAL', 'Opening stock'
FROM items
WHERE quantity > 0
ORDER BY id;
