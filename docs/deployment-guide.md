# Deployment Guide — MahaYatra

> **Target Stack:** GitHub (source) → **Render** (Dockerized Spring Boot 4.2.0 app) → **TiDB Cloud Starter** (managed MySQL-compatible database)

---

## 1. Environments & Profiles

| Environment | Spring Profile | Database | Config File |
|---|---|---|---|
| Local Development | `dev` (default) | Local MySQL 8 (`mahayatra_db`) | `application-dev.yml` |
| Production (Render) | `prod` | TiDB Cloud Starter (TLS/SSL MySQL) | `application-prod.yml` |

Secrets are injected strictly via **environment variables** (see `.env.example` at the project root). Never hardcode production passwords or keys in YAML files.

---

## 2. Required Production Environment Variables

| Variable | Example / Description |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `PORT` | `8080` (Render sets this automatically) |
| `DB_URL` | `jdbc:mysql://<host>:4000/mahayatra_db?sslMode=VERIFY_IDENTITY&useSSL=true` |
| `DB_USERNAME` | TiDB Cloud Starter username |
| `DB_PASSWORD` | TiDB Cloud Starter password |
| `ADMIN_INIT_EMAIL` | Initial admin email (used only when bootstrapping in Phase 4) |
| `ADMIN_INIT_PASSWORD` | Strong initial admin password |
| `PAYMENT_GATEWAY` | `mock` (or `razorpay` when test credentials are provided) |
| `RAZORPAY_KEY_ID` | Optional Razorpay test key ID |
| `RAZORPAY_KEY_SECRET` | Optional Razorpay test key secret |

---

## 3. Docker Build (Configured in Phase 10)

A multi-stage `Dockerfile` will:
1. Build the fat JAR with Eclipse Temurin JDK 21 (`./mvnw -DskipTests package`).
2. Run the JAR with lightweight Eclipse Temurin JRE 21, respecting Render's `PORT` and container memory limits (`-XX:MaxRAMPercentage=75.0`).

---

## 4. Render Free-Tier Notes

- **Cold starts / sleep:** Free Render web services spin down after inactivity (~15 min). First request after sleep may take 30–60 seconds.
- **Memory limit:** 512 MB RAM on the free tier — keep JVM heap bounded with `MaxRAMPercentage` and avoid bloated dependencies.
- **Health check path:** `/actuator/health` (configured in Phase 1).
- **Database migrations:** Flyway runs automatically on startup in `prod`, ensuring schema is created/updated safely before traffic arrives. Hibernate uses `ddl-auto: validate`.

---

## 5. Pre-Deployment Verification Checklist (Phase 10)

- [ ] All tests pass (`.\mvnw.cmd test`).
- [ ] `Dockerfile` builds and runs cleanly locally with `prod` profile.
- [ ] TiDB Cloud Starter database created and SSL connection verified.
- [ ] Environment variables configured in Render dashboard.
- [ ] `/actuator/health` returns `{"status":"UP"}`.
- [ ] Public homepage, login, role guards, and booking flow verified on live URL.
