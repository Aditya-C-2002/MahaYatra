# Deployment Guide — MahaYatra

> **Target Stack:** GitHub (source) → **Render** (2 Dockerized Spring Boot 4.2.0 services) → **TiDB Cloud Starter** (managed MySQL-compatible DB) + **Resend** (HTTPS email API) + **Razorpay Test Mode**

---

## 1. Environments & Profiles

| Environment | Spring Profile | Database | Notification Service |
|---|---|---|---|
| Local Development | `dev` (default) | Local MySQL 8 (`mahayatra_db`) | `http://localhost:8081` (console fallback) |
| Production (Render) | `prod` | TiDB Cloud Starter (TLS/SSL MySQL) | `https://<notification-service>.onrender.com` (Resend API) |

Secrets are injected strictly via **environment variables** (see `.env.example`). Never commit `.env` or hardcode credentials in YAML/Java files.

---

## 2. Step 1 — Create TiDB Cloud Starter Database

1. Sign in to [TiDB Cloud](https://tidbcloud.com/) and create a **Starter** cluster (choose a region near your Render service, e.g., Singapore).
2. Click **Connect** → choose **General / JDBC** and save:
   - Host, Port (`4000`), Username, and Password.
3. Open the TiDB SQL Editor and run:
   ```sql
   CREATE DATABASE IF NOT EXISTS mahayatra_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
4. Build your JDBC URL:
   ```text
   jdbc:mysql://<host>:4000/mahayatra_db?sslMode=VERIFY_IDENTITY&useSSL=true&enabledTLSProtocols=TLSv1.2,TLSv1.3&serverTimezone=Asia/Kolkata
   ```
   Flyway (`V1`–`V3`) creates all tables and seeds the initial roles, destinations, packages, itineraries, and demo hotel options automatically on first startup.

---

## 3. Step 2 — Deploy Notification Microservice on Render

1. In [Render](https://render.com/), click **New +** → **Web Service** → select your `MahaYatra` GitHub repository.
2. Settings:
   - **Name:** `mahayatra-notification`
   - **Runtime:** `Docker`
   - **Root Directory:** `notification-service`
   - **Instance Type:** `Free`
   - **Health Check Path:** `/api/health`
3. Environment Variables:
   - `SPRING_PROFILES_ACTIVE` = `prod`
   - `INTERNAL_API_KEY` = `<generate-strong-random-key>`
   - `RESEND_API_KEY` = `<your-resend-api-key-optional>` *(logs to Render console if omitted)*
   - `EMAIL_FROM_ADDRESS` = `MahaYatra <onboarding@resend.dev>`
4. Deploy and copy the live URL (e.g., `https://mahayatra-notification.onrender.com`).

---

## 4. Step 3 — Deploy Main App (`MahaYatra`) on Render

1. Click **New +** → **Web Service** → select your `MahaYatra` GitHub repository.
2. Settings:
   - **Name:** `mahayatra`
   - **Runtime:** `Docker`
   - **Root Directory:** *(leave blank — repo root)*
   - **Dockerfile Path:** `./Dockerfile`
   - **Instance Type:** `Free`
   - **Health Check Path:** `/actuator/health`
3. Environment Variables:

| Variable | Value / Description |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | TiDB Cloud Starter JDBC URL from Step 1 |
| `DB_USERNAME` | TiDB Cloud Starter username |
| `DB_PASSWORD` | TiDB Cloud Starter password |
| `ADMIN_INIT_EMAIL` | Initial admin email (bootstrapped once if no admin exists) |
| `ADMIN_INIT_PASSWORD` | Strong initial admin password |
| `JWT_SECRET` | Strong random secret (32+ chars) for multi-tab portal JWT cookies |
| `SESSION_COOKIE_SECURE` | `true` (default in `prod` behind Render HTTPS) |
| `PAYMENT_GATEWAY` | `razorpay` (or `mock` for simulated payments) |
| `RAZORPAY_KEY_ID` | Razorpay Test Mode Key ID (`rzp_test_...`) |
| `RAZORPAY_KEY_SECRET` | Razorpay Test Mode Key Secret |
| `NOTIFICATION_SERVICE_URL` | Live URL from Step 2 (e.g. `https://mahayatra-notification.onrender.com`) |
| `NOTIFICATION_SERVICE_API_KEY` | Exact same value as `INTERNAL_API_KEY` in Step 2 |

4. Deploy and wait until Render marks both services **Live**.

---

## 5. Free-Tier Notes

- **Cold starts:** Free web services sleep after ~15 minutes of inactivity. The first request takes ~30–60 seconds to wake up. Because `MahaYatra` calls `notification-service` asynchronously, a sleeping notification service never slows down or fails bookings.
- **Memory limit:** Both Dockerfiles cap JVM heap with `-XX:MaxRAMPercentage=75.0` and run as non-root `spring` users for Render's 512 MB free tier.
- **Ephemeral disk:** Files uploaded to `uploads/` reset when Render restarts a container. Seeded `/images/*.jpg` assets remain intact inside the JAR; plug in Cloudflare R2 / Cloudinary for persistent cloud uploads.
- **Schema safety:** Hibernate uses `ddl-auto: validate` and `open-in-view: false`; Flyway applies `V1`–`V3` safely on startup.

---

## 6. Post-Deployment Smoke Test Checklist

- [ ] `https://<notification-service>.onrender.com/api/health` returns `{"status":"UP",...}`.
- [ ] `https://<mahayatra>.onrender.com/actuator/health` returns `{"status":"UP"}`.
- [ ] Public pages (`/`, `/packages`, `/destinations`, `/contact`) load cleanly.
- [ ] Create synthetic demo Customer (`traveler@mahayatra.local`) & Travel Agent (`agent@mahayatra.local` promoted via `/admin/users`).
- [ ] Verify simultaneous 3-tab login in one browser (`/admin/login`, `/agent/login`, `/customer/login`).
- [ ] Complete a Razorpay Test Mode booking (`success@razorpay`) and confirm email log/delivery in `mahayatra-notification`.
- [ ] Verify `403` on unauthorized portals and `404` on an unknown route.
- [ ] Update `README.md` with your live Render URLs.
