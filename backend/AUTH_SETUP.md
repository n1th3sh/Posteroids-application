# Authentication and deployment setup

The backend exposes JSON username/password authentication, email verification, JWT bearer authentication, and Google OAuth sign-in. Auth users and email verification codes are persisted in PostgreSQL by JPA. With `spring.jpa.hibernate.ddl-auto=update`, Hibernate creates `app_users` and `email_verification_codes` when the service starts and updates existing mappings without dropping data.

## API routes

All routes are under the `/api` context path:

| Method | Route | Purpose |
| --- | --- | --- |
| POST | `/api/auth/register` | JSON `{ "email", "name", "password" }`; creates an unverified account and emails a code |
| POST | `/api/auth/verify-email` | JSON `{ "email", "code" }`; verifies the email and returns `{ "token", "email", "name", "role" }` |
| POST | `/api/auth/resend-code` | JSON `{ "email" }`; sends a replacement code |
| POST | `/api/auth/login` | JSON `{ "email", "password" }`; returns the same token response |
| GET | `/api/auth/me` | Requires `Authorization: Bearer <token>`; returns the current user and a refreshed JWT |
| GET | `/api/auth/providers` | Public; reports enabled sign-in providers so the frontend hides unavailable buttons |
| GET | `/api/oauth2/authorization/google` | Starts Google sign-in |

Catalog GET routes remain public. Other API routes require a valid bearer token. Store the JWT in the frontend's chosen auth state and attach it as `Authorization: Bearer ...`. The Google success handler redirects to `${FRONTEND_URL}/auth/callback#token=...`; the frontend callback reads the fragment, removes it from browser history, and validates it with `/api/auth/me` before saving a session.

Spring Security's OAuth2 login uses its default session-backed authorization request repository to generate and verify OAuth `state`. Keep the backend session cookie available for the top-level redirect back to the API. The success handler accepts only Google identities with `email_verified=true`, provisions or links the local account, and passes the app JWT in the URL fragment. OAuth error redirects use fixed error codes; provider messages are not reflected into the browser.

## Required environment variables

Copy `.env.example` into your deployment's environment settings and provide real values there. Never commit `.env` files or put client secrets in frontend variables. `JWT_SECRET` must be a unique random value with at least 32 UTF-8 bytes. Use a PostgreSQL JDBC URL in `JDBC_DATABASE_URL`; Neon connection strings should use the `jdbc:postgresql://` scheme and `sslmode=require`. Provide `DB_USER` and `DB_PASSWORD` separately.

Create an OAuth client with **Application type: Web application**. For each environment, set the same exact backend callback URL in Google Cloud Console's **Authorized redirect URIs** and `GOOGLE_REDIRECT_URI`:

```text
https://YOUR-RENDER-SERVICE.onrender.com/api/login/oauth2/code/google
```
For local development use `http://localhost:8080/api/login/oauth2/code/google`. Google requires an exact redirect URI match, including scheme, port, path, and trailing slash. This server-side Spring flow uses the redirect URI; Authorized JavaScript origins are not used by the flow. If you also use Google Identity Services in browser JavaScript, add frontend origins separately, such as `http://localhost:3000` and your HTTPS frontend origin. For a public production app, use domains you own or are authorized to use; map a custom API domain to Render and a custom storefront domain to Vercel before submitting the consent screen for production verification.

Set `SPRING_PROFILES_ACTIVE=google-oauth` on the Render backend after its service URL exists and you have set the OAuth credentials and exact redirect URI. For local development with the local email-code profile too, use `SPRING_PROFILES_ACTIVE=local,google-oauth`. Configure the OAuth consent screen app name and support/developer contact email; choose **External** for public customers. While the app is in Testing, add the Google accounts you will test with as test users. This app requests only `openid`, `profile`, and `email`. Store `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, and `GOOGLE_REDIRECT_URI` only in backend environment settings. Set `FRONTEND_URL` to the exact frontend origin with no trailing slash and include it in `CORS_ALLOWED_ORIGINS`. Configure email delivery before enabling email registration. Render Free blocks SMTP ports 25, 465, and 587; use the included Resend HTTPS sender there. Before publishing a production consent screen, provide a homepage and privacy policy on a verified domain and complete Google's applicable domain/brand verification steps.

The React app reads `GET /api/auth/providers` and shows Google sign-in only if the backend profile is enabled. `REACT_APP_OAUTH_BASE_URL` is used for the full-page redirect to the backend OAuth start route; set it to `http://localhost:8080/api` locally and to the Render API domain ending in `/api` in Vercel. `REACT_APP_API_BASE_URL` should point to the same API base in production. Never put the Google client secret in Vercel or any `REACT_APP_*` variable.

For production email verification on a host that allows SMTP, set `MAIL_PROVIDER=smtp` and configure these backend environment variables with your SMTP provider. Render Free blocks SMTP egress; set `MAIL_PROVIDER=resend`, `RESEND_API_KEY`, and `MAIL_FROM` on Render to use Resend's HTTPS API instead. Keep the API key backend-only. Resend's Free plan currently allows 3,000 emails/month and 100/day; verify a domain you control to send mail to users. Its shared test sender is for testing to your own address.

| Variable | Example / purpose |
| --- | --- |
| `MAIL_HOST` | SMTP server hostname |
| `MAIL_PORT` | Usually `587` for STARTTLS |
| `MAIL_USERNAME` | SMTP account username |
| `MAIL_PASSWORD` | SMTP account password or app password |
| `MAIL_SMTP_AUTH` | `true` when the provider requires authentication |
| `MAIL_SMTP_STARTTLS` | `true` when the provider requires STARTTLS |
| `MAIL_FROM` | Sender address verified with the provider |
| `EMAIL_CODE_EXPIRATION_MINUTES` | Optional; defaults to `10` |

When `MAIL_PROVIDER=resend`, the `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH`, and `MAIL_SMTP_STARTTLS` variables are not used. Configure `RESEND_API_KEY` and a `MAIL_FROM` address authorized by your Resend account instead.

The backend stores only a password hash and a hash of the one-time verification code. A successful verification returns a JWT and the frontend signs the user in. If SMTP delivery fails during registration, the API returns `503` and the database transaction rolls back the pending account and code so the user can retry after mail is fixed. Provider details are written to backend logs, not returned to the browser.

## Local development

In IntelliJ, add `-Dspring.profiles.active=local` to the backend run configuration's VM options. To test Google locally, use `-Dspring.profiles.active=local,google-oauth`. Set `GOOGLE_REDIRECT_URI=http://localhost:8080/api/login/oauth2/code/google`, `FRONTEND_URL=http://localhost:3000`, and include `http://localhost:3000` in `CORS_ALLOWED_ORIGINS`. In the frontend's `.env.local`, set `REACT_APP_OAUTH_BASE_URL=http://localhost:8080/api`; leave `REACT_APP_API_BASE_URL` empty to use the CRA API proxy. Keep the backend `.env` in the project root; the backend imports it when the working directory is either the project root or its parent folder. With `local` active, email verification codes are printed in backend logs instead of sent through SMTP; use a local/disposable database and a `JWT_SECRET` of at least 32 bytes. Never enable this profile in production because it logs verification codes. Google sign-in remains disabled unless `google-oauth` and valid backend credentials are supplied.

## Vercel, Render, and Neon

This project is a Spring Boot/Java server; Vercel's Functions runtime does not run this backend. Deploy the React frontend to Vercel and the API to Render using the repository's root `render.yaml` Blueprint (or a Docker Web Service with `backend/` as its root). Use a Neon PostgreSQL database and set `JDBC_DATABASE_URL`, `DB_USER`, and `DB_PASSWORD` only on the Render service. Set the Vercel frontend's API and OAuth base variables to `https://YOUR-RENDER-SERVICE.onrender.com/api`.

Render's Free web service sleeps after 15 minutes without traffic and takes about a minute to wake. Free services also cannot send outbound traffic over SMTP ports 25, 465, or 587. This repository supports Resend's HTTPS email API for verification mail on that plan. Google OAuth does not use SMTP and can work once its backend credentials and exact Render callback URL are configured.

The existing application database is expected to contain `public.app_users`, `public.email_verification_codes`, `public.products`, and `public.categories`. Confirm that the Neon database selected for this deployment has this schema and the intended catalog data before starting the service. Additive Flyway migration `V1__create_cart_and_order_tables.sql` creates only `carts`, `cart_items`, `orders`, and `order_items`. The existing non-empty schema is baselined at version 0 so V1 can run without recreating existing tables. JPA remains on `ddl-auto=update` for the existing application mappings.

## Persistent carts and orders

The API runs under `/api`. Cart and order routes require `Authorization: Bearer <token>` and take the owner only from Spring Security's validated JWT principal. The browser never supplies a user ID or price. The backend reads current catalog prices, calculates totals, and stores order-time product name, image, category, unit-price, and quantity snapshots. Product deletion leaves the order snapshot intact and nulls its product reference.

| Method | Route | Request | Purpose |
| --- | --- | --- | --- |
| GET | `/api/cart` | — | Current user's cart and subtotal |
| PUT | `/api/cart/items/{productId}` | `{ "quantity": 2 }` | Set quantity from 1 to 99 |
| DELETE | `/api/cart/items/{productId}` | — | Remove a cart item |
| POST | `/api/orders` | Shipping address JSON | Place an order and clear the cart items |
| GET | `/api/orders` | — | Current user's order history |
| GET | `/api/orders/{orderId}` | — | One order owned by the current user |

Checkout JSON fields: `name`, `phone`, `addressLine1`, `addressLine2` (optional), `city`, `region`, `postalCode`, and two-letter `countryCode`. New orders have `PLACED` status. Payment is not collected or recorded by these endpoints.

Flyway adds user/product/order foreign keys, quantity and nonnegative amount checks, a unique cart per user, a unique product row per cart, and lookup indexes. It runs automatically at backend startup. No new environment variables are required. `JDBC_DATABASE_URL`, `DB_USER`, and `DB_PASSWORD` stay only on Render; React calls the API using `REACT_APP_API_BASE_URL` and must not connect directly to Neon. For local development, point the API at a local or disposable PostgreSQL database and let Flyway apply V1 there; do not run local schema development against production.

## Frontend cart and checkout integration

```text
Wire the existing Posteroids React cart and checkout screens to the authenticated Spring API. Use the current API base URL and AuthContext token. Do not connect React directly to Postgres/Neon or expose database credentials.

Send Authorization: Bearer <token> for:
- GET /cart -> {id, items:[{productId,name,image,categoryName,unitPrice,quantity,lineTotal}], subtotal, currency}
- PUT /cart/items/{productId} with {quantity} (absolute quantity, 1–99)
- DELETE /cart/items/{productId}
- POST /orders with {name, phone, addressLine1, addressLine2, city, region, postalCode, countryCode}
- GET /orders and GET /orders/{orderId}

Keep the guest cart usable and merge it into the signed-in account cart. Clear guest items only after the server confirms the merge. Prompt guests to sign in before checkout. Show loading, empty, validation, error, confirmation, and order history states. Use server-returned prices and totals; never trust a total supplied by the browser. Orders have PLACED status and this API does not process payment. The backend migration owns the schema; do not create a frontend database schema.
```
