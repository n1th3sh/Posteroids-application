# Prior hosting setup findings

This is based on the local project folders and configuration available during repository setup. The original Vercel and Railway deployment logs were not available, so the exact failure for each earlier deploy cannot be confirmed from logs.

- The code existed in diverging folders and Git branches. The current frontend was in `posteroid/`, the current Spring API was in the separate `posteroids/` folder (which had no Git repository), and `posteroid-release/` was an older combined checkout. The frontend repo's working tree showed the backend folder deleted. A push from one of those locations could therefore leave the host building an older branch or omit the current backend.
- The frontend and backend need different build roots. Vercel needs `frontend/`; Render needs `backend/`. With the wrong root, a provider looks for the wrong package/build files.
- The API uses `/api` as its context path. Vercel must set `REACT_APP_API_BASE_URL` to the current Render domain plus `/api`. An unset or outdated value sends browser requests to the wrong host.
- The React app uses browser history routes. Without the Vercel fallback in `frontend/vercel.json`, refreshing a nested route can return a hosting 404.
- A hosting provider does not read the local `backend/.env`. Database credentials, `JWT_SECRET`, allowed frontend origins, and optional Google/mail settings must be set as service environment variables. Missing or stale database variables can stop Spring Boot during startup; a CORS origin mismatch can block browser requests.
- The local Java run failed on DNS resolution for the Neon host because the active Wi-Fi resolver refused that hostname. Google DNS resolved it and the PostgreSQL port was reachable after the adapter DNS change. That local DNS issue is separate from the host build configuration.

The earlier Vercel and Railway projects were connected to the older `n1th3sh/Posteroids` repository, not this `n1th3sh/Posteroids-application` repository. Their saved API URLs and failures do not establish that this repository is deployed. For the current setup, use Vercel for `frontend/` and Render for `backend/`; do not copy the previous Railway service configuration.
