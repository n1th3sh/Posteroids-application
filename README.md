# Posteroids Application

Posteroids is a storefront in one Git repository, with two independently deployed services:

- `frontend/` — React storefront, deployed to Vercel.
- `backend/` — Spring Boot REST API, deployed to Railway. PostgreSQL is hosted separately (Neon).

## Local development

1. Configure backend variables from `backend/.env.example` in `backend/.env`. Keep real credentials out of Git.
2. Use a local or disposable PostgreSQL database for schema work. Flyway and Hibernate can update the schema when the backend starts.
3. Start the API from `backend/` with `mvnw.cmd spring-boot:run` on Windows or `./mvnw spring-boot:run` on macOS/Linux. With the `local` profile active, verification codes are printed in backend logs.
4. Run `npm ci` and `npm start` from `frontend/`. Leave `REACT_APP_API_BASE_URL` empty locally to use the CRA proxy to `http://localhost:8080`.

## Vercel frontend

Create a Vercel project from this repository and set **Root Directory** to `frontend`. Use Create React App and `npm run build`. The included `frontend/vercel.json` routes browser navigation back through `index.html`, so direct links such as `/orders` and `/auth/callback` can load.

Set `REACT_APP_API_BASE_URL` in Vercel to the Railway API URL ending in `/api`, for example `https://YOUR-RAILWAY-SERVICE.up.railway.app/api`. CRA embeds this value during the build, so redeploy after changing it.

For Google sign-in, also set `REACT_APP_OAUTH_BASE_URL` to the Railway API base (preferably your own custom API domain) ending in `/api`. Configure the backend with `SPRING_PROFILES_ACTIVE=google-oauth`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, and the exact `GOOGLE_REDIRECT_URI` registered in Google Cloud Console. See `backend/AUTH_SETUP.md` for the local callback and console checklist. Never add the Google client secret to Vercel or any `REACT_APP_*` variable.

## Railway backend

Create a Railway service from this repository and set **Root Directory** to `backend`. Set its config-as-code file to `/backend/railway.toml`; Railway keeps that path relative to the repository even when a service root directory is set. The config selects the Dockerfile build and the `/api/products` health check. The Dockerfile builds with Java 21.

Set these variables on the Railway backend service:

- `JDBC_DATABASE_URL`, `DB_USER`, `DB_PASSWORD` — PostgreSQL connection details. For Neon, use the current JDBC URL with SSL enabled.
- `JWT_SECRET` — a unique random value of at least 32 bytes.
- `FRONTEND_URL` and `CORS_ALLOWED_ORIGINS` — the Vercel origin(s), with no `/api` suffix.
- `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_REDIRECT_URI` — only when Google sign-in is enabled. The callback must match the Google Cloud Console setting and the Railway API domain.
- `MAIL_*` — SMTP credentials if registration should send email verification codes.

Railway provides `PORT`. Vercel and Railway build from separate root directories, so each service can deploy from the same GitHub repository. The browser app must call the public Railway API; it must never receive database credentials.

## Security

Do not commit `.env` files or place secrets in source. `frontend/.env.example` and `backend/.env.example` contain setup examples only. Variables beginning with `REACT_APP_` are included in the public browser bundle; use them only for public values such as the API base URL.
