# Runs the React app with the Vite dev server (hot reload). Used by docker-compose.yml,
# which mounts ./frontend over /app so edits on your machine show up immediately.
FROM node:22-alpine
WORKDIR /app

# Install exact versions from package-lock.json. Cached until the lock file changes.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .

EXPOSE 5173
# --host 0.0.0.0 lets the browser on your machine reach the server inside the container.
CMD ["npm", "run", "dev", "--", "--host", "0.0.0.0"]
