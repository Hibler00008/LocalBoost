# LocalBoost

LocalBoost is a modular monolith: one Spring Boot backend, one MySQL database, and a React frontend. Backend packages group authentication, users, profiles, campaigns, applications, collaborator chat, and the AI assistant.

## Stack and scope

- Java 21, Spring Boot, Maven, Spring Security, and basic JWT bearer authentication.
- MySQL 8.4, Spring Data JPA/Hibernate, and Flyway schema migrations.
- React, JavaScript, Vite, React Router, Tailwind CSS, and native fetch.
- WebSockets and STOMP with Spring's in-process broker and MySQL message persistence.
- Google Gemini `generateContent` through Spring RestClient. No AI SDK, RAG, embeddings, vector database, or access to application data.

Accounts, basic profiles, campaign filters and management, applications, and accept/reject decisions remain. Recommendations, matching scores, dashboards, financial summaries, matching-only profile/campaign fields, and payment placeholders have been removed. Axios and MongoDB dependencies are removed.

## Run locally

Requirements: Java 21, Maven, Node.js 22+, and MySQL 8.4 (or Docker Compose).

Copy `backend/.env.example` to `backend/.env`, fill in the database password and a random JWT secret, then export its values in your shell:

```bash
set -a
. backend/.env
set +a
docker compose up -d --wait
```

If using an existing MySQL installation, create the `localboost` database and a user with schema/data privileges, and set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` accordingly. Flyway creates the tables; Hibernate validates the schema. Start with a fresh MySQL database. Existing MongoDB records are not automatically transferred or deleted.

In the backend directory, using the exported environment:

```bash
mvn spring-boot:run
```

In a second terminal, in the frontend directory:

```bash
npm ci
npm run dev
```

Open http://localhost:5173. The API defaults to http://localhost:8080/api. Set `VITE_API_BASE_URL` in `frontend/.env` to change it. CORS and WebSocket origins permit localhost and 127.0.0.1 on port 5173; update both configurations for a deployed frontend. Use HTTPS for deployment.

## Authentication and messaging

Registration returns a JWT; the browser sends it in the Authorization header. Logout clears the local token. Tokens expire after 24 hours by default; there are no sessions, refresh tokens, or token revocation lists.

Collaborator chat opens after an application is accepted. The browser sends messages through authenticated REST and receives live messages through STOMP. STOMP sending is also supported at `/app/messages.send`. Connect to `/ws` with an Authorization bearer header in the STOMP CONNECT frame and subscribe to `/user/queue/messages` and `/user/queue/errors`. Messages are committed to MySQL before broadcasting and can be reloaded from conversation history. The broker supports a single backend instance.

Campaigns with applications or messages cannot be deleted; close them to preserve collaboration history.

## Gemini assistant

Set `GEMINI_API_KEY` and `GEMINI_MODEL` in the backend environment to enable the assistant. Select an available model ID in Google AI Studio. The key never goes to the browser. Without configuration, the rest of the application still works and the assistant returns a clear unavailable message.

Signed-in users can submit a question at `/assistant`. Each question is independent, with a 4,000-character limit, a bounded output, and request timeouts. Only the question and a static instruction are sent to Google. Questions and answers are displayed for the current page visit and are not persisted. Provider errors are returned without exposing credentials or internal provider details.

API reference: https://ai.google.dev/api/generate-content

## Verification

```bash
# backend directory; Docker must be running
mvn clean verify

# frontend directory
npm run build
```

Backend tests use a temporary MySQL 8.4 container. They exercise JWT login, role and ownership checks, profiles, campaign filtering, duplicate applications, decisions, persisted WebSocket delivery, protected deletion, and assistant validation. Gemini response/error tests mock Google and need no API key.
