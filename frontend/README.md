# DeployFlow — Phase 1 frontend

A React + Vite frontend for the DeployFlow final-year project.

## Current phase

This repository contains **Phase 1 only**. It is a frontend prototype with local demo state.

- Login screen is the first page for visitors
- Registration screen with full name, email, password and confirm password
- Demo accounts are saved in this browser; login checks the registered email and password hash
- Workspace routes are protected and redirect signed-out visitors to login
- Visible Logout button clears the active session
- Overview dashboard
- Projects list and filters
- Create project flow
- Project details with GitHub, EC2 and build configuration tabs
- Deployment history
- Settings page
- Responsive layout

No Spring Boot backend, PostgreSQL, GitHub OAuth, SSH connection, real deployment, or CI/CD has been implemented yet. Actions that depend on those services are clearly represented as later-phase placeholders.

## Requirements

- Node.js 20 LTS or newer
- npm
- VS Code (recommended)

## Windows PowerShell setup

1. Extract the ZIP.
2. Open the extracted `deployflow-phase1` folder in VS Code.
3. Open Terminal → New Terminal.
4. Run:

```powershell
node -v
npm -v
npm install
npm run dev
```

5. Open the local URL printed by Vite, usually `http://localhost:5173`.

## Production build check

```powershell
npm run build
npm run preview
```

## Folder structure

```text
deployflow-phase1/
├── index.html
├── package.json
├── vite.config.js
├── README.md
└── src/
    ├── main.jsx
    ├── App.jsx
    └── styles.css
```

## Demo notes

- The dashboard and deployment records are sample data in `src/data.js`.
- Creating a project updates browser-session React state; it is not saved to a database.
- The login/register flow is a local-browser demonstration. Registration stores the user's full name, email and a SHA-256 password hash in this browser's local storage; login checks that demo record. This is not production authentication: client-side hashes and local storage are not a secure account system. Real authentication, salted password hashing, server-side sessions/tokens and user-specific database ownership will be implemented with Spring Boot in Phase 2.
- GitHub, EC2 and deployment actions are intentionally not connected yet.

## Next milestone

After you run this frontend and approve Phase 1, we will begin Phase 2: Java 21 + Spring Boot backend, with a proper layered structure and real APIs.
