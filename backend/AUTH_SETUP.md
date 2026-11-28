# Authentication setup

Posteroids uses email and password accounts. Registration validates the name, email, and password, saves the account in PostgreSQL, and returns a signed JWT session. Passwords are stored as BCrypt hashes. The backend validates `JWT_SECRET` at startup so an invalid secret cannot leave a saved account behind after a failed registration.

## API

| Method | Endpoint | Behavior |
|---|---|---|
| POST | `/api/auth/register` | JSON `{ "email", "name", "password" }`; creates an account and returns `{ "token", "email", "name", "role" }` |
| POST | `/api/auth/login` | JSON `{ "email", "password" }`; returns a JWT session |
| GET | `/api/auth/me` | Validates the bearer token and returns the current account |

Names must be 1–100 characters and passwords 8–72 characters. Registration signs in the new account immediately. Existing password accounts remain in `app_users`. Old accounts without a password cannot sign in through this email/password-only flow; do not re-register them by taking over the same email address.

## Backend configuration

Set these values in the backend environment:

- `JDBC_DATABASE_URL`, `DB_USER`, `DB_PASSWORD` — PostgreSQL connection.
- `JWT_SECRET` — random secret with at least 32 UTF-8 bytes.
- `CORS_ALLOWED_ORIGINS` — frontend origins, comma-separated and without a path.

There are no mail-provider or OAuth settings. Flyway migration V2 drops the unused `email_verification_codes` table, and V3 removes the unused `email_verified` column. They preserve `app_users` account rows, password hashes, carts, and orders.

## Local development

1. Copy `backend/.env.example` to `backend/.env` and fill in a local/disposable PostgreSQL connection plus a unique 32-byte `JWT_SECRET`.
2. From `backend/`, run `mvnw.cmd spring-boot:run` on Windows or `./mvnw spring-boot:run` on macOS/Linux.
3. From `frontend/`, run `npm ci` and `npm start`. Keep `REACT_APP_API_BASE_URL` empty to use the CRA proxy to `http://localhost:8080`.

## Vercel and Render

Deploy `frontend/` to Vercel and `backend/` to Render. Set `REACT_APP_API_BASE_URL` in Vercel to the Render API URL ending in `/api` (for example `https://YOUR-RENDER-SERVICE.onrender.com/api`) and redeploy. On Render configure the database variables, generated `JWT_SECRET`, and `CORS_ALLOWED_ORIGINS` with the Vercel site origin. Never expose database credentials or `JWT_SECRET` to the frontend.
