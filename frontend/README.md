# Frontend

React app for the ZyansSmallDIHH e-store, built with Vite and React Router.

## Run it

Needs Node 22.22 or newer.

```bash
npm install
npm run dev      # http://localhost:5173
npm run build    # production build into dist/
npm run lint
```

The dev server forwards `/api` and `/images` to the backend at `http://localhost:8080`, so start the backend first. To point at a different backend, set `API_PROXY_TARGET` (Docker Compose uses `http://backend:8080`).

## Structure

```text
src/
├── main.jsx          Entry point: mounts the router
├── router.jsx        Every URL and the page it shows
├── index.css         Base styles
├── api/              The only code that talks to the backend
│   ├── client.js     fetch wrapper: JSON, cookies, turns error responses into ApiError
│   ├── items.js      Catalog endpoints
│   └── health.js     Health check
├── components/       Shared UI: Layout (header, nav, footer), ApiStatus, PagePlaceholder
├── pages/            One component per route
└── shopfloor/        Pixel-art scene, sprites and hotspots
```

Pages never call `fetch` directly. To use a new endpoint, add a function to the matching file in `api/` (or create one, e.g. `api/auth.js`), then call that function from the page.
