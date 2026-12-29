# Campus Issues Service (MS6)

Microservice Spring Boot for campus problem reports (equipment, electricity, cleanliness, internet, other).  
Port: **8086** · Eureka name: **`campus-issues`** · Gateway route: **`/api/issues/**`**

## Running Locally

### 1. Start the PostgreSQL database
From `Backend/campus-issues-service/`:

```powershell
docker compose up -d issues-db
```

This starts PostgreSQL on **`localhost:5436`** with database `issues_db` and default credentials `postgres` / `postgres`.

Make sure **RabbitMQ** (default `localhost:5672`, `guest` / `guest`), **Eureka** (`8761`), and the **API Gateway** (`8090`) are also running if you want full integration and notifications.

### 2. Enable demo mode in IntelliJ
In your Run Configuration for `CampusIssuesApplication`, set:

```text
Active profiles: cloud,local
```

The `local` profile enables `app.security.demo-mode=true` (accepting the `X-Student-Id` header when no `Authorization: Bearer` token is sent) with **`demo-admin-ids: [2]`**.

### 3. Create student 1 and admin 2 in your User Management (MS1)
The frontend login verifies user IDs against your own **User Management** database. Before testing, create:
- **Student** account with ID **`1`** (`role: STUDENT`)
- **Admin** account with ID **`2`** (`role: ADMIN`)

If your admin account gets a different numeric ID, override it with the environment variable `APP_SECURITY_DEMO_ADMIN_IDS` or update `demo-admin-ids` in `src/main/resources/application-local.yml`.

### 4. Photos storage
Uploaded photos are stored locally in:

```text
./data/photos
```

This directory is excluded from Git via `.gitignore` (`data/`).

## Environment Variables

`src/main/resources/application.yml` uses the same environment variables as `docker-compose.yml`:

| Variable | Default |
|---|---|
| `DB_HOST` | `localhost` |
| `DB_PORT` | `5436` |
| `DB_NAME` | `issues_db` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | `postgres` |
| `RABBITMQ_HOST` | `localhost` |
| `RABBITMQ_PORT` | `5672` |
| `RABBITMQ_USERNAME` | `guest` |
| `RABBITMQ_PASSWORD` | `guest` |
| `APP_SECURITY_DEMO_MODE` | `false` (`true` in `local` profile) |
| `APP_SECURITY_DEMO_ADMIN_IDS` | empty (`[2]` in `local` profile) |
| `APP_MESSAGING_EXCHANGE` | `issues.events` |

## Authentification Keycloak

Les jetons sont validés avec le realm Keycloak `user-management` (`KEYCLOAK_ISSUER_URI`). Les rôles viennent de `realm_access.roles`. L'ID numérique de l'utilisateur est obtenu par `GET /api/users/me` sur User Management (`USER_SERVICE_URL`, port 8081), qui doit donc être démarré.
