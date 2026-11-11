# EECS 4413 E-Store — Week 1 Plan


## Goals

By Wed Nov 18, anyone on the team can run `docker compose up` and get a working backend with real login and a searchable catalog served from a seeded database. Week 1 runs Thu Nov 12 to Wed Nov 18 and covers no UI polish.

Done means:

- [ ] Stack agreed and repo created with all four members as collaborators (TA added later)
- [ ] Database schema created by a migration script, with 30+ products seeded, each with an image
- [ ] DAO layer for users, addresses and items, used by all services
- [ ] Register, sign in, sign out and "who am I" endpoints working, passwords hashed
- [ ] Catalog endpoints: list, filter, search, sort and product detail including stock
- [ ] Postman collection covering every Week 1 endpoint
- [ ] Docker Compose runs the database, backend and frontend shell

## Stack decisions (lock in on day 1)

The plan below assumes React + Node/Express + PostgreSQL. If the team picks Spring Boot instead, the layering and schema stay the same, and only the code changes.

| Layer | Default choice | Why | Alternative |
| --- | --- | --- | --- |
| Frontend | React (Vite) + React Router | Counts as tech outside class; fast setup | Angular |
| Backend | Node.js + Express | Same language end to end; quick REST APIs | Spring Boot (closer to course Java) |
| Database | PostgreSQL 16 | Solid transactions for checkout stock checks | MySQL 8 |
| DB access | `pg` driver + hand-written DAOs | Makes the required DAO pattern visible to the TA | Knex query builder inside DAOs |
| Auth | bcrypt + JWT in an httpOnly cookie | Hashed passwords count toward the encryption bonus | express-session |
| Images | Static files in `backend/public/images` | Simple; admin upload can be added later | Cloudinary |
| Deploy | Docker Compose, then Render or Azure | Docker avoids the 5–8% local-only penalty | Railway |

Open questions:

- [ ] Which product category is the store selling? Pick one now so seed data and filters make sense.
- [ ] Who is the team captain, and is the team registered?

## Architecture and repo structure

The backend follows routes → controllers → services → DAOs, which is the MVC + DAO story the TA grades. Controllers never touch SQL, and DAOs never contain business rules.

Each layer only calls the one below it:

```text
┌──────────────────────────────────────────────────────────┐
│ React views (frontend)                                   │
│ Catalog, cart, checkout, account, admin pages            │
└──────────────────────────────────────────────────────────┘
                     │  HTTP + JSON
                     ▼
┌──────────────────────────────────────────────────────────┐
│ Routes + controllers (API gateway)                       │
│ Validate input, call one service, send JSON              │
└──────────────────────────────────────────────────────────┘
                     │
                     ▼
┌──────────────────────────────────────────────────────────┐
│ Services (business logic)                                │
│ [Identity]*   [Catalog]*   [Cart]        [Ordering]      │
│ register,     list,        cart state,   checkout,       │
│ sign in       filter, sort Week 2        Week 3          │
└──────────────────────────────────────────────────────────┘
                     │
                     ▼
┌──────────────────────────────────────────────────────────┐
│ DAOs (one per table)                                     │
│ UserDao, AddressDao, ItemDao; OrderDao later             │
└──────────────────────────────────────────────────────────┘
                     │
                     ▼
┌──────────────────────────────────────────────────────────┐
│ PostgreSQL                                               │
│ Reached through one Singleton connection pool            │
└──────────────────────────────────────────────────────────┘
* = built in Week 1
```

Week 1 builds the full stack of layers but only the Identity and Catalog services; Cart and Ordering plug into the same slots later.

```text
estore/
├── docker-compose.yml
├── .env.example
├── db/migrations/
│   ├── 001_schema.sql
│   └── 002_seed.sql
├── backend/
│   ├── Dockerfile
│   ├── public/images/          # product images, named by SKU
│   └── src/
│       ├── app.js
│       ├── routes/             # auth.routes.js, item.routes.js
│       ├── controllers/        # authController.js, itemController.js
│       ├── services/           # authService.js, catalogService.js
│       ├── dao/                # db.js (Singleton pool), UserDao.js, AddressDao.js, ItemDao.js
│       └── middleware/         # requireAuth.js, validate.js, errorHandler.js
├── frontend/
│   ├── Dockerfile
│   └── src/                    # pages/, components/, api/client.js
└── postman/estore.postman_collection.json
```

## Database schema and seed data

Create every core table this week, even the ones Weeks 2 and 3 use, so nobody has to migrate mid-build. This fixes the sample schema's problems: one item per order, `INT` prices, a broken foreign key, and a missing category on `d001`.

| Table | Key columns | Notes |
| --- | --- | --- |
| `users` | id, email (unique), password_hash, first_name, last_name, role ('customer' or 'admin'), created_at | Seed one admin account |
| `addresses` | id, user_id, type ('billing' or 'shipping'), street, city, province, country, postal_code, phone | Saved defaults for checkout |
| `payment_methods` | id, user_id, card_holder, card_last4, card_brand, expiry, token | Never store full card numbers |
| `items` | id, sku, name, description (TEXT), category, brand, model, price DECIMAL(10,2), quantity, image_url, created_at | Indexes on category, brand, price |
| `carts` / `cart_items` | cart_id, user_id or session_id; item_id, quantity | Used in Week 2 |
| `orders` | id, user_id, status, subtotal, tax, total, shipping fields, created_at | Used in Week 3 |
| `order_items` | order_id, item_id, quantity, unit_price | Price copied at purchase time |

```sql
CREATE TABLE items (
  id           SERIAL PRIMARY KEY,
  sku          VARCHAR(20) UNIQUE NOT NULL,
  name         VARCHAR(120) NOT NULL,
  description  TEXT NOT NULL,
  category     VARCHAR(60) NOT NULL,
  brand        VARCHAR(60) NOT NULL,
  model        VARCHAR(60),
  price        DECIMAL(10,2) NOT NULL CHECK (price >= 0),
  quantity     INT NOT NULL CHECK (quantity >= 0),
  image_url    VARCHAR(255) NOT NULL,
  created_at   TIMESTAMP DEFAULT NOW()
);
```

Seed data checklist:

- [ ] 30+ items across at least 4 categories and 6 brands, so filters return something interesting
- [ ] A few items with quantity under 5 (for the "almost gone" bonus later) and one at 0
- [ ] An image file for every item, named by SKU
- [ ] 1 admin and 3 customer accounts with saved addresses and a mock card
- [ ] Schema and seed files in `db/migrations/` (001_schema.sql, 002_seed.sql), run automatically by Docker on first start

## Week 1 API endpoints

Week 1 ships 9 endpoints. All return JSON, and errors use one shape: `{ "error": { "code": "...", "message": "..." } }` with a matching HTTP status.

| Method | Path | Purpose | Auth |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | Create account (name, email, password, optional address) | None |
| POST | `/api/auth/login` | Check password, set JWT cookie | None |
| POST | `/api/auth/logout` | Clear the cookie | Signed in |
| GET | `/api/auth/me` | Current user, or 401 | Signed in |
| GET | `/api/items` | List with `?category=&brand=&model=&q=&sort=price_asc\|price_desc\|name_asc\|name_desc&page=` | None |
| GET | `/api/items/:id` | Product detail including `quantity` remaining | None |
| GET | `/api/items/facets` | Distinct categories, brands and models for filter menus | None |
| GET | `/api/health` | Returns 200 when the DB is reachable; used by Docker | None |
| GET | `/images/:file` | Static product images | None |

Robustness rules to build in from the start (the spec grades input handling):

- Validate every request body and query string; reject unknown sort values with 400
- Use parameterized queries only, never string-built SQL
- Return 409 for a duplicate email and 401 for a wrong password, without saying which field was wrong
- Whitelist sort columns in the DAO rather than passing user input into `ORDER BY`

## Docker setup

Three containers from day 2 onward, so "works on my machine" problems surface in Week 1 rather than in demo week.

```yaml
services:
  db:
    image: postgres:16
    environment:
      POSTGRES_DB: estore
      POSTGRES_USER: estore
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - ./db/migrations:/docker-entrypoint-initdb.d   # runs schema + seed on first start
      - dbdata:/var/lib/postgresql/data
    ports: ["5432:5432"]
  backend:
    build: ./backend
    environment:
      DATABASE_URL: postgres://estore:${DB_PASSWORD}@db:5432/estore
      JWT_SECRET: ${JWT_SECRET}
    depends_on: [db]
    ports: ["4000:4000"]
  frontend:
    build: ./frontend
    depends_on: [backend]
    ports: ["5173:5173"]
volumes:
  dbdata:
```

- [ ] Commit `.env.example` and keep the real `.env` out of git
- [ ] Document `docker compose down -v` in the README for resetting the database to seed state
- [ ] Add a GitHub Actions check that builds both images on every pull request

## Task split and schedule

Split by role, not by layer of one feature, so nobody blocks anyone after Friday. Replace the role names with teammates' names once roles are agreed.

| Due | Task | Owner | Status |
| --- | --- | --- | --- |
| Thu Nov 12 | Kickoff call: confirm stack, store category, roles; create repo and branch rules | Everyone | Not started |
| Fri Nov 13 | Repo skeleton, Dockerfiles, Compose with Postgres running | DevOps | Not started |
| Fri Nov 13 | Schema migration for all tables | Data/DB | Not started |
| Sat Nov 14 | DB connection pool (Singleton) and `UserDao`, `AddressDao`, `ItemDao` | Backend | Not started |
| Sat Nov 14 | React shell: routing, layout, API client, empty catalog page | Frontend | Not started |
| Sun Nov 15 | Seed data and product images | Data/DB | Not started |
| Mon Nov 16 | Auth service and endpoints, bcrypt, JWT cookie, auth middleware | Backend | Not started |
| Mon Nov 16 | Login and register forms wired to the API | Frontend | Not started |
| Tue Nov 17 | Catalog service: list, filter, search, sort, detail, facets | Backend | Not started |
| Tue Nov 17 | GitHub Actions build check and README run instructions | DevOps | Not started |
| Wed Nov 18 | Postman collection for all Week 1 endpoints | Data/DB | Not started |
| Wed Nov 18 | End-of-week demo to each other from a fresh clone | Everyone | Not started |

With three people, DevOps and Data/DB merge into one role. The frontend can build the catalog page against mock JSON until the catalog API lands on Tuesday.

## End-of-week checklist

Week 1 is done when a teammate who wrote none of the code can clone the repo and pass every check below.

- [ ] `docker compose up` on a fresh clone starts all three services with no manual steps
- [ ] Register a new user, sign out, sign back in, and `GET /api/auth/me` returns them
- [ ] Wrong password returns 401; duplicate email returns 409
- [ ] Catalog filters by category, brand and model, searches by keyword, and sorts both ways by price and name
- [ ] Product detail shows remaining quantity and an image
- [ ] Every endpoint has a passing request in the Postman collection

Capture these for the report as you go, since they are hard to reconstruct in December:

- Why the team chose this stack (one paragraph)
- The ER diagram, exported from the final schema
- Patterns used so far: MVC, DAO, Singleton connection pool, Factory for DAOs if you add one
- Who built what this week, for the contribution section
- Problems hit and how they were fixed