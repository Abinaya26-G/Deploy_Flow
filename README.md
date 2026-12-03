# DeployFlow – Phase 2 Full Stack Starter

This package contains:
- `frontend/`: the existing React + Vite UI, updated so Register/Login call the real Spring Boot API.
- `backend/`: Java 21 Spring Boot REST API with JWT authentication, BCrypt password hashing, JPA and PostgreSQL.
- `database/`: SQL to create the PostgreSQL database.

## 1. PostgreSQL setup (Windows)
Open pgAdmin → connect to your local PostgreSQL server → Query Tool → run:
```sql
CREATE DATABASE deployflow;
```
If the database already exists, do not run CREATE DATABASE again.

Open `backend/src/main/resources/application.properties` and set your actual PostgreSQL username/password. Default values are `postgres` / `postgres`; change the password to match your installation.

## 2. Start backend
Open CMD:
```cmd
cd /d D:\Users\abina\Downloads\DeployFlow\deployflow-phase1\backend
mvn clean spring-boot:run
```
Backend runs at `http://localhost:9090`.
Hibernate creates/updates the `users` and `projects` tables automatically after it connects to PostgreSQL.

## 3. Start frontend
Open a second CMD window:
```cmd
cd /d D:\Users\abina\Downloads\DeployFlow\deployflow-phase1\frontend
npm install
npm run dev
```
Open the Vite URL, normally `http://localhost:5173`.

If you prefer to keep your current frontend folder, copy the updated `frontend/src/App.jsx`, `frontend/src/styles.css`, `frontend/src/services/api.js`, and `frontend/.env.example` into your existing frontend folder. Do not overwrite your project root with this package's `frontend` folder if your folder names differ.

## 4. Test
1. Register a new account in the UI.
2. Confirm a row appears in PostgreSQL `users`.
3. Logout and log in again.
4. Check that invalid passwords are rejected.
5. Register another user and verify accounts are separate.

## API endpoints
| Method | URL | Auth |
|---|---|---|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public |
| GET | `/api/me` | JWT |
| GET | `/api/projects` | JWT |
| POST | `/api/projects` | JWT |
| PUT | `/api/projects/{id}` | JWT |
| DELETE | `/api/projects/{id}` | JWT |

Example registration JSON:
```json
{"fullName":"Priya Kumar","email":"priya@example.com","password":"password123"}
```
Auth response returns a JWT token, user ID, full name and email. Protected requests use `Authorization: Bearer <token>`.

## Scope note
This is the first integrated backend foundation: real registration/login and user-owned project CRUD APIs. The current frontend login/register screens are wired to the backend. The Projects page now loads the authenticated user's projects from GET /api/projects, and Create Project saves records through POST /api/projects. The dashboard project count and recent project list use database-backed projects. Deployment data and remaining deployment features are still placeholders. Deployment execution, GitHub integration, EC2 SSH, logs, rollback and CI/CD are later phases. No feature is represented as implemented before it exists.

## Security before production
- Replace the development JWT secret with a strong secret stored outside source control.
- Use HTTPS, rate limiting, database backups and schema migrations (Flyway).
- Never store EC2 private keys as plaintext; implement encryption/key handling before EC2 configuration.
- Do not expose this local development server to the public internet.
