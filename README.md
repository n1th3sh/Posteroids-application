# Posteroids Application

Posteroids is a storefront in one Git repository, with two independently deployed services:

- `frontend/` — React storefront, deployed to Vercel.
- `backend/` — Spring Boot REST API, deployed to Render. PostgreSQL is hosted separately (Neon).

## Local development

1. Configure backend variables from `backend/.env.example` in `backend/.env`. Keep real credentials out of Git.
2. Use a local or disposable PostgreSQL database for schema work. Flyway and Hibernate can update the schema when the backend starts.
3. Start the API from `backend/` with `mvnw.cmd spring-boot:run` on Windows or `./mvnw spring-boot:run` on macOS/Linux. With the `local` profile active, verification codes are printed in backend logs.
4. Run `npm ci` and `npm start` from `frontend/`. Leave `REACT_APP_API_BASE_URL` empty locally to use the CRA proxy to `http://localhost:8080`.

## Vercel frontend

Create a Vercel project from this repository and set **Root Directory** to `frontend`. Use Create React App and `npm run build`. The included `frontend/vercel.json` routes browser navigation back through `index.html`, so direct links such as `/orders` and `/auth/callback` can load.

Set `REACT_APP_API_BASE_URL` in Vercel to the Render API URL ending in `/api`, for example `https://YOUR-RENDER-SERVICE.onrender.com/api`. CRA embeds this value during the build, so redeploy after changing it.

For Google sign-in, also set `REACT_APP_OAUTH_BASE_URL` to the Render API base ending in `/api`. Configure the backend with `SPRING_PROFILES_ACTIVE=google-oauth`, `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, and the exact `GOOGLE_REDIRECT_URI` registered in Google Cloud Console. See `backend/AUTH_SETUP.md` for the local callback and console checklist. Never add the Google client secret to Vercel or any `REACT_APP_*` variable.

## Render backend

Create a Render Blueprint from this repository using the root `render.yaml`, or create a Web Service manually with **Root Directory** `backend`, **Runtime** Docker, and **Plan** Free. The included `backend/Dockerfile` builds with Java 21, and the health check uses `/api/products`.

Set these variables on the Render backend service:

- `JDBC_DATABASE_URL`, `DB_USER`, `DB_PASSWORD` — PostgreSQL connection details. For Neon, use the current JDBC URL with SSL enabled.
- `JWT_SECRET` — a unique random value of at least 32 bytes. `render.yaml` asks Render to generate this value.
- `FRONTEND_URL` and `CORS_ALLOWED_ORIGINS` — the Vercel origin(s), with no `/api` suffix.
- `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_REDIRECT_URI` — only when Google sign-in is enabled. The callback must match the Google Cloud Console setting and the Render API domain.
- `MAIL_PROVIDER`, `RESEND_API_KEY`, `MAIL_FROM` — email verification settings for Resend on Render Free. Use SMTP settings instead only on a host that permits SMTP egress.

Render provides `PORT`. Vercel and Render build from separate root directories, so each service can deploy from the same GitHub repository. The browser app must call the public Render API; it must never receive database credentials. Render Free services sleep after 15 minutes idle and may take about a minute to wake. The Blueprint selects Resend's HTTPS API for verification mail because SMTP is blocked on Render Free; set `RESEND_API_KEY` and a sender address accepted by your Resend account.

The Render Blueprint leaves database and frontend-origin values unset rather than storing credentials in Git. Supply them in Render's initial Blueprint form or service environment settings. After the service has a URL, add the Google OAuth variables and `SPRING_PROFILES_ACTIVE=google-oauth` in Render, then register the exact callback URL in Google Cloud Console. Configure the Render service URL in both Vercel frontend variables.

## Security

Do not commit `.env` files or place secrets in source. `frontend/.env.example` and `backend/.env.example` contain setup examples only. Variables beginning with `REACT_APP_` are included in the public browser bundle; use them only for public values such as the API base URL.
