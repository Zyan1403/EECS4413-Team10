# EECS 4413 Team 10 E-Store

An online music store with a pixel-art shop floor. Customers walk into a top-down store drawn in the style of pixelart, hover over a section of the shop, and click into it to browse that part of the catalog.

Built for EECS 4413 (Building E-Commerce Systems), York University, Fall 2026.

## Submission

- **Source code and SQL scripts:** submitted on eClass, and also on GitHub at https://github.com/Zyan1403/EECS4413-Team10. Download the zip and extract it, or clone the repo; everything below runs from that folder (the one containing this README).
- **SQL scripts:** in [`backend/src/main/resources/db/migration/`](backend/src/main/resources/db/migration/): `V1__schema.sql` (tables), `V2__seed.sql` (catalog) and `V3__seed_demo_accounts_orders.sql` (demo accounts and orders). The backend runs them automatically on first start.
- **How to run:** with Docker, see [Running the app](#running-the-app). Without Docker, see [Running on localhost without Docker](#running-on-localhost-without-docker).
- **Admin account:** `admin@zyansons.test` / `Admin@4413`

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

## Running the app

**Deployment:** the app is deployed with **Docker Compose**, so it runs on any machine with Docker. It is not hosted in the cloud, so there is no public link. Docker Compose starts everything: the database (created and filled with demo data on first start), the backend API, the mock payment service and the website.

**Prerequisites:** [Docker Desktop](https://www.docker.com/products/docker-desktop/) (on Windows, with the WSL2 backend; it includes Docker Compose). On Windows, also install [Git for Windows](https://git-scm.com/downloads) and run the commands below in Git Bash. Nothing else is needed: Java, Node and PostgreSQL run inside the containers.

**1. Get the code.** Download the zip from eClass and extract it, or clone the repo:

```bash
git clone https://github.com/Zyan1403/EECS4413-Team10.git
cd EECS4413-Team10
```

Open a terminal in that folder (the one with `docker-compose.yml`).

**2. Settings file: already included.** The zip and the repo both come with a ready-to-use `.env` in the project folder, filled with local-only demo values (`DB_USER`, `DB_PASSWORD`, `JWT_SECRET`), so there is nothing to set up. These values only work for the local Docker database and are not used anywhere else.

If `.env` is missing (for example, a hidden-file setting dropped it while extracting), recreate it:

```bash
cp .env.example .env
openssl rand -base64 24    # paste the result after DB_PASSWORD=
openssl rand -base64 48    # paste the result after JWT_SECRET=
```

On Windows, run these in Git Bash. If a value is missing, Compose stops and names it.

**3. Start everything.**

```bash
docker compose up --build
```

The first build downloads dependencies and takes a few minutes. It is ready when `http://localhost:8080/api/health` shows `{"status":"UP"}`.

| Service | URL |
| --- | --- |
| Website | http://localhost:5173 |
| Backend API | http://localhost:8080/api |
| Health check | http://localhost:8080/api/health |
| Mock payment service | http://localhost:8081/payments/authorize (called by the backend at checkout) |
| PostgreSQL | localhost:5433 (user and database `estore`) |

**Demo accounts** (created by the seed data, with some past orders so the purchase and sales history aren't empty):

| Role | Email | Password |
| --- | --- | --- |
| Admin | `admin@zyansons.test` | `Admin@4413` |
| Customer | `sam@zyansons.test` (also `priya@` and `marcus@zyansons.test`) | `Customer@4413` |

The demo customers have a saved address and card, so checkout can use them right away. The mock payment service **denies every 3rd payment**, which shows the "Credit Card Authorization Failed." message; try again and the next one goes through.

**Stop:** `docker compose down`. **Start again from fresh demo data:** `docker compose down -v`, then `docker compose up --build`.

Compose runs four containers, so everyone gets the same Postgres, Java and Node versions:

| Service | Image | Notes |
| --- | --- | --- |
| `db` | `postgres:16-alpine` | Data kept in the `dbdata` volume |
| `backend` | Built from [`backend/Dockerfile`](backend/Dockerfile) | Java 21, `docker` profile, starts once `db` is healthy |
| `payment-service` | Built from [`payment-service/Dockerfile`](payment-service/Dockerfile) | Java 21, the mock bank; only the backend calls it |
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

**Port already in use?** Another app is using 5173, 8080, 8081 or 5433. Stop it, or change the left-hand number of that service's `ports:` entry in your own copy of `docker-compose.yml` and don't commit that change.

### Running on localhost without Docker

**1. Install:**

- [Java 21 (JDK)](https://adoptium.net/temurin/releases/?version=21)
- [Node.js](https://nodejs.org/) 22.22 or newer
- [PostgreSQL 16](https://www.postgresql.org/download/)

Maven isn't needed: the included `mvnw` script downloads it. On Windows, run the commands below in Git Bash.

**2. Create the database.** Open `psql` as the `postgres` user (on Windows, the "SQL Shell (psql)" app) and run this with a password of your choice, using only letters and digits:

```sql
CREATE USER estore WITH PASSWORD 'your-password';
CREATE DATABASE estore OWNER estore;
```

**3. Update the settings file.** Open the included `.env` in the project folder (or create it with `cp .env.example .env`) and set these values:

```properties
DB_USER=estore
DB_PASSWORD=your-password
DATABASE_URL=jdbc:postgresql://localhost:5432/estore
JWT_SECRET=paste the output of: openssl rand -base64 48
```

`JWT_SECRET` must be on one line. `5432` is PostgreSQL's default port; change it if yours is different.

**4. Start the three parts,** each in its own terminal opened in the project folder:

```bash
cd payment-service && sh mvnw spring-boot:run      # terminal 1: http://localhost:8081
```

```bash
cd backend && sh mvnw spring-boot:run              # terminal 2: http://localhost:8080
```

```bash
cd frontend && npm install && npm run dev          # terminal 3: http://localhost:5173
```

The backend creates the tables and demo data on its first start. Open http://localhost:5173 and sign in with the demo accounts above. Press Ctrl+C in each terminal to stop.

### Production (Docker)

[`docker-compose.prod.yml`](docker-compose.prod.yml) runs the built app the way it is deployed: nginx serves the React build and forwards `/api` and `/images` to the backend, so the site is one origin. Only nginx is published; Postgres, the backend and the payment service stay inside the Compose network. It uses the same `.env` as development, with its own project name and database volume, so it never touches your development data.

```bash
docker compose -f docker-compose.prod.yml up --build -d   # website on http://localhost
docker compose -f docker-compose.prod.yml ps              # every service should say (healthy)
docker compose -f docker-compose.prod.yml down            # stop (the database is kept)
docker compose -f docker-compose.prod.yml down -v         # stop and delete the database (re-seeded on next start)
```

Flyway creates the schema and seed data on the first start. The API and payment service aren't published in this setup, so run the Postman collection and curl tests against the development setup above. Optional settings: `HTTP_PORT` (default 80), `PUBLIC_URL`, and `BACKEND_PROFILE=cloud` once the site is behind HTTPS, so the login cookie is sent over HTTPS only (see [`.env.example`](.env.example)).

### Environment variables

All configuration comes from one `.env` file in the project root. The submitted zip and the repo include a ready-made `.env` with local-only demo values so the app runs with no setup; [`.env.example`](.env.example) is the template if you need to recreate it.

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

`.env` is included in both the submitted zip and this repo for convenience, even though `.gitignore` lists it. Its values are for local Docker use only; a real deployment would use different values set in the host's secret settings, never in a file.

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
├── docker-compose.yml           Development setup (the one in "Running the app")
├── docker-compose.prod.yml      Production setup: nginx + built frontend
├── .env                         Ready-made local settings (local demo values)
├── .env.example                 Template for .env
├── backend/                     Spring Boot app (main API)
│   └── src/main/java/.../estore/
│       ├── controller/          REST endpoints: validate input, call a service, return JSON
│       ├── service/             Business logic: identity, catalog, cart, ordering, admin
│       ├── dao/                 DAO interfaces; dao/jdbc/ implements them, the only place SQL lives
│       ├── model/               Domain classes: User, Item, Order, ...
│       └── config/              Security, data source, CORS
│   └── src/main/resources/
│       ├── db/migration/        Flyway scripts: V1 schema, V2 catalog, V3 demo accounts and orders
│       └── static/images/       Product images, named by SKU
├── payment-service/             Mock payment web service (denies every 3rd payment)
├── frontend/                    React app (nginx.conf and Dockerfile.prod for production)
│   └── src/
│       ├── pages/               Shop floor, catalog, product, cart, checkout, account, admin
│       ├── components/          Shared UI pieces
│       ├── shopfloor/           Pixel-art scene, sprites, hotspots and sound demos
│       ├── forms/               Shared form validation
│       ├── assets/              Site art (PNG), sounds and their source files; see its README
│       └── api/                 API client: the only code that calls the backend
├── postman/                     Postman collection and curl script for every endpoint
└── docs/                        Requirements checklist, database design, class diagram, wireframes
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
- [`docs/class-diagram.md`](docs/class-diagram.md): class diagram of the layers

## API

All routes are under `/api`, with JSON in and out. Every endpoint has a request, with example bodies, in the Postman collection under [`postman/`](postman/).

All errors use one shape:

```json
{ "error": { "code": "NOT_FOUND", "message": "Item not found" } }
```

## Testing

**API tests** (back-end test cases for every endpoint, including bad input). Start the app first, then either:

- **Postman:** import [`postman/estore.postman_collection.json`](postman/estore.postman_collection.json) and run the whole collection with the Collection Runner, or from the command line with `npx newman run postman/estore.postman_collection.json`
- **curl:** `bash postman/curl-tests.sh` prints one PASS/FAIL line per request

Both create test customers, a product and orders each run; `docker compose down -v` resets the data. See [`postman/README.md`](postman/README.md).

**Unit tests** (no running app needed):

| Part | Command | What runs |
| --- | --- | --- |
| Backend | `cd backend && sh mvnw verify` | Controller, service and architecture tests; coverage report in `backend/target/site/jacoco/index.html` |
| Payment service | `cd payment-service && sh mvnw test` | The approve/deny rule and request validation |
| Frontend | `cd frontend && npm install && npm test` | Form validation and sound demo helpers (Vitest) |

GitHub Actions runs the backend, payment service and frontend checks on every pull request.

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
- Sound demos: synthesized by the team (`frontend/src/assets/source/make_sound_demos.py`), no third-party samples
- Fonts: [Press Start 2P](https://fonts.google.com/specimen/Press+Start+2P) and [Pixelify Sans](https://fonts.google.com/specimen/Pixelify+Sans), via Google Fonts
