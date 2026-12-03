# DeployFlow Backend (Phase 2)

Java 21 + Spring Boot 3.4 + PostgreSQL + JWT.

## Run PostgreSQL
Create a database named `deployflow` in pgAdmin or psql:
```sql
CREATE DATABASE deployflow;
```
The application creates/updates tables through Hibernate (`ddl-auto=update`) on startup. Configure DB username/password in `src/main/resources/application.properties` or environment variables.

## Configure
Edit `src/main/resources/application.properties`:
- `spring.datasource.username`
- `spring.datasource.password`
- `app.jwt.secret` (use a random secret of at least 32 bytes)
- `app.cors.allowed-origin` (default Vite URL)

## Start
```cmd
mvn clean spring-boot:run
```
Backend: http://localhost:9090

## API
- POST `/api/auth/register` `{ "fullName":"Priya", "email":"priya@example.com", "password":"password123" }`
- POST `/api/auth/login` `{ "email":"priya@example.com", "password":"password123" }`
- GET `/api/me` (Bearer token)
- GET/POST `/api/projects` (Bearer token)
- PUT/DELETE `/api/projects/{id}` (Bearer token)

Registration/login response includes `token`, `id`, `fullName`, `email`. Send `Authorization: Bearer <token>` on protected endpoints.

## Important
This is a development baseline. Before production, use a strong secret from environment variables, HTTPS, rate limiting, secure secret management, migrations (Flyway), refresh-token/session strategy, and tests. SSH private keys must never be stored as plaintext. Deployment execution endpoints are intentionally not implemented yet.


## GitHub OAuth (Phase 5 - backend)

Set `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET`, and `GITHUB_TOKEN_ENCRYPTION_SECRET` in the environment before starting Spring Boot. The encryption secret must be at least 32 characters and must remain unchanged while encrypted tokens are stored. Configure the GitHub OAuth App callback as `http://localhost:9090/api/github/callback`.

Authenticated endpoints:
- `POST /api/github/oauth/start` returns an authorization URL.
- `GET /api/github/status` returns the current user's connection status.
- `GET /api/github/repositories` lists repositories accessible to the connected GitHub account.
- `DELETE /api/github/connection` disconnects the account.

GitHub redirects to the public callback endpoint. A short-lived, single-use OAuth state is stored in PostgreSQL and associated with the currently authenticated DeployFlow user. OAuth tokens are encrypted using AES-GCM before storage. The callback redirects to the frontend with `?github=connected` or `?github=error`.
