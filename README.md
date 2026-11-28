# Posteroids Application

Posteroids is a storefront in one Git repository, with two independently deployed services:

- `frontend/` — React storefront, deployed to Vercel.
- `backend/` — Spring Boot REST API, deployed to Render. PostgreSQL is hosted separately (Neon).

## Local development

1. Configure backend variables from `backend/.env.example` in `backend/.env`. Keep real credentials out of Git.
2. Use a local or disposable PostgreSQL database for schema work. Flyway and Hibernate can update the schema when the backend starts.
3. Start the API from `backend/` with `mvnw.cmd spring-boot:run` on Windows or `./mvnw spring-boot:run` on macOS/Linux.
4. Run `npm ci` and `npm start` from `frontend/`. Leave `REACT_APP_API_BASE_URL` empty locally to use the CRA proxy to `http://localhost:8080`.

## Vercel frontend

Create a Vercel project from this repository and set **Root Directory** to `frontend`. Use Create React App and `npm run build`. The included `frontend/vercel.json` routes browser navigation back through `index.html`, so direct links such as `/orders` can load.

Set `REACT_APP_API_BASE_URL` in Vercel to the Render API URL ending in `/api`, for example `https://YOUR-RENDER-SERVICE.onrender.com/api`. CRA embeds this value during the build, so redeploy after changing it.

Email and password registration creates the account in PostgreSQL and returns a JWT session. There is no email verification or Google sign-in flow.

## Render backend

Create a Render Blueprint from this repository using the root `render.yaml`, or create a Web Service manually with **Root Directory** `backend`, **Runtime** Docker, and **Plan** Free. The included `backend/Dockerfile` builds with Java 21, and the health check uses `/api/products`.

Set these variables on the Render backend service:

- `JDBC_DATABASE_URL`, `DB_USER`, `DB_PASSWORD` — PostgreSQL connection details. For Neon, use the current JDBC URL with SSL enabled.
- `JWT_SECRET` — a unique random value of at least 32 bytes. `render.yaml` asks Render to generate this value.
- `CORS_ALLOWED_ORIGINS` — the Vercel origin(s), with no `/api` suffix.

Render provides `PORT`. Vercel and Render build from separate root directories, so each service can deploy from the same GitHub repository. The browser app must call the public Render API; it must never receive database credentials. Render Free services sleep after 15 minutes idle and may take about a minute to wake. Email/password registration does not require an email service or a custom domain.

The Render Blueprint leaves database and frontend-origin values unset rather than storing credentials in Git. Supply them in Render's initial Blueprint form or service environment settings. Set the Render service URL ending in `/api` as `REACT_APP_API_BASE_URL` in Vercel, then redeploy the frontend. Email/password registration will fail if the frontend still points to its own Vercel URL or the backend is unavailable.

## Security

Do not commit `.env` files or place secrets in source. `frontend/.env.example` and `backend/.env.example` contain setup examples only. Variables beginning with `REACT_APP_` are included in the public browser bundle; use them only for public values such as the API base URL.
