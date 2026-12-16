# TaskFlow — Task Manager

A full-stack task board backed by Java, Spring Boot and PostgreSQL. Create and prioritize tasks, track deadlines, search by text, and share individual tasks with other registered users.

The frontend is served by Spring Boot itself, so no separate development server or CORS configuration is required.

## Features

- Responsive task board with To do, In progress and Completed columns.
- User registration and JWT-based sign-in; authenticated users can only read owned or explicitly shared tasks.
- Owners can create, edit, delete and share their tasks. Collaborators have read-only access. No privileged admin dashboard is claimed.
- Search, priority filters, ownership views and overdue counts.
- Validated request DTOs, safe registration responses and consistent JSON errors.
- PostgreSQL persistence using Spring Data JPA, with the existing task and user schema retained.

## Architecture

```mermaid
flowchart LR
  U[Browser workspace] -->|Same-origin REST + bearer JWT| S[Spring Security]
  S --> C[Controllers / validated DTOs]
  C --> B[Task and user services]
  B --> R[Spring Data JPA]
  R --> P[(PostgreSQL)]
```

## Local setup

Java 17 and PostgreSQL are required. The included Maven wrapper downloads Maven on first use.

```bash
git clone https://github.com/connectwithsagar/TaskManager.git
cd TaskManager/taskmanager/taskmanager-backend
```

Create a fresh PostgreSQL database and a restricted database account. Set the following environment variables in the shell or IDE run configuration (the app does not automatically load a .env file).

| Variable | Example / purpose |
| --- | --- |
| DB_URL | jdbc:postgresql://localhost:5432/task_db |
| DB_USER | Your dedicated database user |
| DB_PASSWORD | Your database password |
| JWT_SECRET | Base64-encoded random signing key, at least 32 decoded bytes |
| JWT_EXPIRATION_MS | 3600000 by default (1 hour) |
| DB_SCHEMA_MODE | update for local development; review migrations before production |
| BIND_ADDRESS | 127.0.0.1 by default; set 0.0.0.0 only when needed for hosting |
| PORT | 8080 by default |

Generate a **new** signing key locally using `openssl rand -base64 32`. On Windows PowerShell you can use `[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))` in PowerShell 7. Keep the result private; configure secrets in the hosting dashboard instead of the repository.

Linux/macOS:

```bash
bash ./mvnw spring-boot:run
```

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Open http://localhost:8080, register, and create your first task. Registration requires a 3–32 character username and a password of at least 12 characters, within BCrypt's 72-byte limit.

## REST API

| Method | Route | Access |
| --- | --- | --- |
| POST | /api/auth/register | Public; returns id and username only |
| POST | /api/auth/login | Public; returns signed token |
| GET | /api/tasks | Authenticated; owned and shared tasks |
| GET | /api/tasks/{id} | Owner or collaborator |
| POST | /api/tasks | Authenticated; caller becomes owner |
| PUT | /api/tasks/{id} | Owner |
| DELETE | /api/tasks/{id} | Owner |
| PUT | /api/tasks/{id}/collaborators/{username} | Owner |

Send an `Authorization: Bearer <token>` header for task requests. Task body:

```json
{
  "title": "Review project",
  "description": "Prepare the next release",
  "priority": "MEDIUM",
  "status": "PENDING",
  "dueDate": "2027-01-15"
}
```

Priority is LOW, MEDIUM or HIGH. Status is PENDING, IN_PROGRESS or COMPLETED. Date is optional. Titles are limited to 200 characters and descriptions to 255.

## Verification

```bash
node --test tests/board-utils.test.cjs
bash ./mvnw verify
```

The six frontend logic tests passed locally. Five backend integration tests use a real PostgreSQL test database and cover registration responses, unauthenticated or malformed requests, task isolation, collaborator access, owner deletion and malicious payload fields. The GitHub Actions workflow uses a disposable PostgreSQL service and a generated test signing key. **Do not run the integration tests against a real user database.** A local Spring Boot compile and live browser/API test remain pending.

## Security and deployment notes

The old application properties committed a database password and JWT signing secret. Removing those values from the new configuration does not remove them from Git history. Treat the old values as compromised, rotate them, invalidate old tokens, and review whether historical commits need cleanup. Never reuse the previous secret.

JWTs are kept in browser session storage for this demonstration; script injection could still expose them. The frontend uses text-safe DOM rendering and a same-origin content security policy. Browser logout removes the local token; it cannot revoke an already copied token before expiry. For public production use add TLS, rate limiting, monitoring, token revocation/session management and reviewed database migrations. Sharing currently grants read-only access and has no removal UI.

No database records have been modified by the repository edit. The previous admin page was an unverified shell and now links to the shared workspace. No live deployment has been performed.
