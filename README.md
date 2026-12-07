# EECS4413-Team10

#  EECS 4413 Team 10 E-Store

An online music store with a pixel-art shop floor. Customers walk into a top-down store drawn in the style of pixelart, hover over a section of the shop, and click into it to browse that part of the catalog.

Built for EECS 4413 (Building E-Commerce Systems), York University, Fall 2026.

## Features

**Customers**
- Register, sign in and sign out; manage profile, saved addresses and card, and purchase history
- Browse the catalog by section from the shop floor, or from a regular catalog view
- Filter by category, brand and model; search by keyword; sort by price or name
- Product pages with description, price, image and stock remaining
- Shopping cart with live totals; items are kept when you go back to shopping
- Checkout with saved or one-time billing and shipping details, and mock payment processing

**Administrators**
- Sales history, filterable by customer, product and date
- Customer accounts: view and update customer details and purchase history
- Inventory: adjust stock, add new products, view inventory history

**Store sections** (the shop floor's six areas): Guitars · Basses · Keys & Pianos · Drums · Amps · Pedals & Accessories

## Tech stack

| Layer | Technology |
| --- | --- |
| Frontend | React (Vite), React Router |
| Backend | Spring Boot 3 (Java 21), Spring Security |
| Payment | Separate Spring Boot service (mock payment rules) |
| Database | PostgreSQL 16, migrations with Flyway |
| Data access | DAO pattern: DAO interfaces implemented with `JdbcTemplate` |
| Runtime | Docker Compose |

## Running locally

**Prerequisites:** Docker Desktop (on Windows, with the WSL2 backend) and Git.

```bash
git clone https://github.com/Zyan1403/EECS4413-Team10.git
cd EECS4413-Team10
cp .env.example .env        # then fill in the values
docker compose up --build
```

| Service | URL |
| --- | --- |
| Website | http://localhost:5173 |
| Backend API | http://localhost:8080/api |
| Health check | http://localhost:8080/api/health |
| PostgreSQL | localhost:5433 (user and database `estore`) |

**Demo accounts** (created by the seed data):

| Role | Email | Password |
| --- | --- | --- |
| Admin | [ADMIN EMAIL] | [PASSWORD] |
| Customer | [CUSTOMER EMAIL] | [PASSWORD] |

Compose runs three containers, so everyone gets the same Postgres, Java and Node versions:

| Service | Image | Notes |
| --- | --- | --- |
| `db` | `postgres:16-alpine` | Data kept in the `dbdata` volume |
| `backend` | Built from [`backend/Dockerfile`](backend/Dockerfile) | Java 21, `docker` profile, starts once `db` is healthy |
| `frontend` | Built from [`frontend/Dockerfile`](frontend/Dockerfile) | Node 22, Vite dev server, forwards `/api` and `/images` to `backend` |

**Day-to-day commands:**

```bash
docker compose up --build          # start everything (add -d to run in the background)
docker compose up --build backend  # rebuild the backend after Java changes
docker compose logs -f backend     # follow one service's logs
docker compose down                # stop (the database is kept)
```

Frontend edits reload in the browser right away, because `frontend/` is mounted into the container. Backend changes need a rebuild (the line above). You can also stop the `backend` container and run it from your IDE with the `local` profile, which still uses the database on `localhost:5433`.

If `npm install` adds packages, rebuild the frontend with `docker compose up --build -V frontend`. The `-V` flag drops the container's old `node_modules`.

**Reset the database to its seeded state:**

```bash
docker compose down -v
docker compose up --build
```

**Port already in use?** Another app is using 5173, 8080 or 5433. Stop it, or change the left-hand number of that service's `ports:` entry in your own copy of `docker-compose.yml` and don't commit that change.

### Production (Docker)

[`docker-compose.prod.yml`](docker-compose.prod.yml) runs the built app the way it is deployed: nginx serves the React build and forwards `/api` and `/images` to the backend, so the site is one origin. Only nginx is published; Postgres, the backend and the payment service stay inside the Compose network. It uses the same `.env` as development, with its own project name and database volume, so it never touches your development data.

```bash
docker compose -f docker-compose.prod.yml up --build -d   # website on http://localhost
docker compose -f docker-compose.prod.yml ps              # every service should say (healthy)
docker compose -f docker-compose.prod.yml down            # stop (the database is kept)
docker compose -f docker-compose.prod.yml down -v         # stop and delete the database (re-seeded on next start)
```

Flyway creates the schema and seed data on the first start. Optional settings: `HTTP_PORT` (default 80), `PUBLIC_URL`, and `BACKEND_PROFILE=cloud` once the site is behind HTTPS, so the login cookie is sent over HTTPS only (see [`.env.example`](.env.example)).

### Environment variables

All configuration comes from one git-ignored `.env` file in the repo root. Copy [`.env.example`](.env.example) and fill in your own values; nobody shares passwords, and each teammate generates their own.

| Variable | Used by | Purpose |
| --- | --- | --- |
| `DB_PASSWORD` | db, backend | PostgreSQL password. **Required** |
| `JWT_SECRET` | backend | Signs login tokens. At least 32 random bytes. **Required** |
| `DB_USER` | db, backend | PostgreSQL user (default `estore`) |
| `DATABASE_URL` | backend | JDBC URL. Each profile has a default; **required** in `cloud`. Compose ignores it and always uses `db:5432` |
| `DB_POOL_SIZE` | backend | Most database connections open at once (default 10; 5 in `cloud`). Not passed through by Compose |
| `DB_CONNECTION_TIMEOUT` | backend | How long a request waits for a free connection, e.g. `30s` (default). Not passed through by Compose |
| `CORS_ALLOWED_ORIGINS` | backend | Frontend origins allowed to call the API. **Required** in `cloud` |
| `SPRING_PROFILES_ACTIVE` | backend | `local` (default), `docker` or `cloud` |
| `VITE_API_BASE_URL` | frontend | API base URL if not same-origin `/api`. Public, so never put a secret here |

If a required value is missing, the backend refuses to start and names the missing variable.

Never commit `.env`. Only `.env.example` belongs in the repo. Cloud values go in the host's secret settings, never in a file.

### Config profiles

| Profile | When | Database | Where secrets come from |
| --- | --- | --- | --- |
| `local` | Backend run from the IDE or `./mvnw spring-boot:run` | `localhost:5433` | `.env` in the repo root (loaded automatically) |
| `docker` | Backend run by `docker compose up` | `db:5432` inside the Compose network | `.env`, passed through by Compose |
| `cloud` | Deployed backend | `DATABASE_URL` (no default) | The cloud host's environment/secret settings |

The profile files are in [`backend/src/main/resources/`](backend/src/main/resources/): `application.properties` holds shared settings, and `application-<profile>.properties` holds overrides. None of them contain secrets.

## Project structure

```text
EECS4413-Team10/
├── docker-compose.yml
├── .env.example
├── backend/                     Spring Boot app (main API)
│   └── src/main/java/.../estore/
│       ├── controller/          REST endpoints: validate input, call a service, return JSON
│       ├── service/             Business logic: identity, catalog, cart, ordering, admin
│       ├── dao/                 DAO interfaces + implementations: the only place SQL lives
│       ├── model/               Domain classes: User, Item, Order, ...
│       └── config/              Security, data source, CORS
│   └── src/main/resources/
│       ├── db/migration/        Flyway scripts: V1__schema.sql, V2__seed.sql
│       └── static/images/       Product images, named by SKU
├── payment-service/             Mock payment web service
├── frontend/                    React app
│   └── src/
│       ├── pages/               Shop floor, catalog, product, cart, checkout, account, admin
│       ├── components/          Shared UI pieces
│       ├── shopfloor/           Pixel-art scene, sprites and hotspots
│       ├── assets/              Site art (PNG) and its editable source files; see its README
│       └── api/                 API client
├── postman/                     Postman collection for every endpoint
└── docs/                        Design notes, ER diagram, API reference
```

## Architecture

The backend uses MVC with a DAO layer. Each layer only calls the one below it:

```text
React views  →  Controllers  →  Services  →  DAOs  →  PostgreSQL
                                   ↓
                            Payment service
```

Controllers never contain SQL, and DAOs never contain business rules. Full design details, class diagrams and the ER diagram are in [`docs/`](docs/) and in the project report:

- [`docs/database.md`](docs/database.md): database design, ER diagram and the reasons behind it ([`docs/schema.sql`](docs/schema.sql) has the SQL)
- [`docs/requirements.md`](docs/requirements.md): every spec requirement as a checklist, with IDs (C01, A01…) to reference in PRs

## API

The full endpoint reference is in [`docs/api.md`](docs/api.md), and every endpoint has a request in the Postman collection under [`postman/`](postman/).

All errors use one shape:

```json
{ "error": { "code": "NOT_FOUND", "message": "Item not found" } }
```

## Testing

- **API tests:** import `postman/estore.postman_collection.json` into Postman and run the collection against a running stack.
- **Unit tests:** `cd backend && ./mvnw test`

## Team workflow

**Branches.** Never push to `main` directly. Create a branch from `main` for each task:

| Prefix | Use for | Example |
| --- | --- | --- |
| `feature/` | New functionality | `feature/catalog-sort` |
| `fix/` | Bug fixes | `fix/login-401` |
| `chore/` | Setup, config, CI, Docker | `chore/docker-healthcheck` |
| `docs/` | Documentation and report material | `docs/erd` |

**Pull requests.**
- One task from the tracking sheet per PR, small enough to review in about 15 minutes
- Title starts with the task ID, e.g. `T25: catalog filters and search`
- Ask a teammate to look it over, but an approving review is not required to merge
- The author merges once the checks pass, using squash and merge
- Don't merge if the GitHub Actions build is failing

**Tracking sheet.**
- Put your name in **Owner** when you take a task
- Set **Status** to *In progress* when you open the branch, and *Done* when the PR is merged
- Add the PR link to the task's row

**Check-ins.** Weekly team call on [DAY, TIME]. A short async update in the group chat on other days: what you finished, what's next, and anything blocking you.

## Team
- Ayaan Mecklai
- Hamza Panwala
- Vansh Madan
- Zyan Mulla

## Credits

- Product images: sources listed in [`docs/image-sources.md`](docs/image-sources.md)
- Pixel art (list of every file in [`frontend/src/assets/`](frontend/src/assets/README.md)):
  - Store background: made by the team
  - Characters: [Fantasy RPG – Medieval townsfolk](https://franuka.itch.io/) by [Franuka](https://twitter.com/franuka_art), licensed [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)
  - Instruments sprite sheet: [Instrument and More](https://lullabyjazz.itch.io/insturment-and-more) by LullabyJazz
  - Counter: [SOURCE TO BE ADDED]
- Sound demos: synthesized by the team (`frontend/src/assets/source/make_sound_demos.py`), no third-party samples
- Fonts: [FONT NAME], via Google Fonts
