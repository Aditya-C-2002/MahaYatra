# Deployment Guide — MahaYatra

> **Target Stack:** GitHub (source) → **Render** (Dockerized Spring Boot 4.2.0 app) → **TiDB Cloud Starter** (managed MySQL-compatible database)

---

## 1. Environments & Profiles

| Environment | Spring Profile | Database | Config File |
|---|---|---|---|
| Local Development | `dev` (default) | Local MySQL 8 (`mahayatra_db`) | `application-dev.yml` |
| Production (Render) | `prod` | TiDB Cloud Starter (TLS/SSL MySQL) | `application-prod.yml` |

Secrets are injected strictly via **environment variables** (see `.env.example` at the project root). Never commit `.env` or hardcode production passwords in YAML files.

---

## 2. Step 1 — Create TiDB Cloud Starter Database

1. Sign in to [TiDB Cloud](https://tidbcloud.com/) and create a **Starter** cluster (choose a region close to your Render region, e.g., Singapore / Mumbai if available).
2. Click **Connect** → choose **General / JDBC** and note:
   - Host (e.g., `gateway01.<region>.prod.aws.tidbcloud.com`)
   - Port (`4000`)
   - Username (e.g., `<prefix>.root`)
   - Password (generated once — save it safely)
3. Open the TiDB SQL Editor (or MySQL client with TLS) and create the database:
   ```sql
   CREATE DATABASE mahayatra_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
4. Build your JDBC URL:
   ```text
   jdbc:mysql://<host>:4000/mahayatra_db?sslMode=VERIFY_IDENTITY&useSSL=true&enabledTLSProtocols=TLSv1.2,TLSv1.3&serverTimezone=Asia/Kolkata
   ```
   Flyway (`V1`–`V3`) will create all tables and seed the initial roles, destinations, packages, itineraries, and demo hotel options automatically on first startup.

---

## 3. Step 2 — Deploy Docker Service on Render

1. Push your latest `main` branch to GitHub.
2. In [Render](https://render.com/), click **New +** → **Web Service** → connect your `MahaYatra` GitHub repository.
3. Configure the service:
   - **Runtime:** `Docker`
   - **Branch:** `main`
   - **Instance Type:** `Free`
   - **Dockerfile Path:** `./Dockerfile` (uses `.dockerignore` and runs as a non-root user)
   - **Health Check Path:** `/actuator/health`
4. Add the environment variables below under **Environment**.

---

## 4. Required Production Environment Variables

| Variable | Value / Description |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `PORT` | `8080` (Render sets this automatically; Spring Boot binds to `${PORT:8080}`) |
| `DB_URL` | TiDB Cloud Starter JDBC URL from Step 1 |
| `DB_USERNAME` | TiDB Cloud Starter username |
| `DB_PASSWORD` | TiDB Cloud Starter password |
| `ADMIN_INIT_EMAIL` | Initial admin email (used once on startup if no admin exists) |
| `ADMIN_INIT_PASSWORD` | Strong initial admin password |
| `SESSION_COOKIE_SECURE` | `true` (default in `prod` behind Render HTTPS; set `false` only for local HTTP tests) |
| `PAYMENT_GATEWAY` | `mock` |

---

## 5. Docker Configuration Notes

The multi-stage `Dockerfile`:
1. Normalizes `mvnw` line endings (`sed -i 's/\r$//' mvnw`) so Windows checkouts build cleanly on Linux.
2. Pre-downloads dependencies (`dependency:go-offline`) and builds the fat JAR with Eclipse Temurin JDK 21 (`-DskipTests`).
3. Copies only the JAR into lightweight Eclipse Temurin JRE 21 and runs as a non-root `spring` user.
4. Bounds JVM heap memory with `-XX:MaxRAMPercentage=75.0` for Render's 512 MB free tier.

Optional local container verification (requires Docker Desktop):
```powershell
docker build -t mahayatra:local .
docker run --rm -p 8080:8080 `
  -e SPRING_PROFILES_ACTIVE=prod `
  -e SESSION_COOKIE_SECURE=false `
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/mahayatra_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata" `
  -e DB_USERNAME=root `
  -e DB_PASSWORD="YOUR_LOCAL_MYSQL_PASSWORD" `
  mahayatra:local
```

---

## 6. Render Free-Tier Notes

- **Cold starts / sleep:** Free web services spin down after ~15 minutes of inactivity. First request after sleep takes ~30–60 seconds.
- **Database pool:** `application-prod.yml` limits HikariCP to `maximum-pool-size: 5` and `minimum-idle: 1` for low-memory friendliness.
- **Forwarded headers:** `server.forward-headers-strategy: framework` ensures HTTPS redirects and secure cookies work correctly behind Render's TLS proxy.
- **Schema safety:** Hibernate uses `ddl-auto: validate` and `open-in-view: false`; Flyway applies `V1`–`V3` safely before traffic is served.

---

## 7. Pre- & Post-Deployment Checklist

- [x] All unit, integration, RBAC, and CSRF tests pass (`.\mvnw.cmd test` — 20/20 passing).
- [x] Multi-stage `Dockerfile` and `.dockerignore` configured with non-root user and JVM memory cap.
- [x] `application-prod.yml` configured with strict env vars, Hikari pool limits, proxy headers, and secure cookies.
- [ ] TiDB Cloud Starter database (`mahayatra_db`) created and TLS connection verified.
- [ ] Render Web Service created and environment variables configured.
- [ ] `/actuator/health` returns `{"status":"UP"}` on the live URL.
- [ ] Homepage, registration/login, role guards (`403`), unknown route (`404`), booking, and mock payment flow verified on the live URL.
