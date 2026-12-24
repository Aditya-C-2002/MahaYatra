# Git & GitHub Workflow — MahaYatra

> Regular, meaningful commits document progress cleanly for your portfolio and make rollbacks safe.

---

## 1. Repository & Branch Setup

- **Default branch:** `main`
- **Commit style:** Conventional Commits (`feat:`, `fix:`, `docs:`, `chore:`, `test:`, `refactor:`)

If no remote is configured yet, create an empty repository on GitHub (e.g., `MahaYatra`) **without** a README/LICENSE, then run in PowerShell:

```powershell
git remote add origin https://github.com/<your-username>/MahaYatra.git
git branch -M main
git push -u origin main
```

---

## 2. Standard Milestone Commit Checklist

Before committing any milestone:

```powershell
# 1. Check modified and untracked files (verify NO .env or secrets!)
git status

# 2. Run Maven tests via Maven Wrapper
.\mvnw.cmd test

# 3. Stage changes
git add .

# 4. Commit with a descriptive milestone message
git commit -m "feat: scaffold Spring Boot application"

# 5. Push to GitHub
git push origin main
```

---

## 3. Milestone Commit Plan

| Phase | Target Commit Message |
|---|---|
| Phase 1 | `chore: initialize MahaYatra Spring Boot project` |
| Phase 2 | `feat: configure MySQL, Flyway schema, and domain entities` |
| Phase 3 | `feat: build public website pages with Thymeleaf fragments` |
| Phase 4 | `feat: implement Spring Security authentication and RBAC` |
| Phase 5 | `feat: implement customer booking workflow` |
| Phase 6 | `feat: implement travel agent portal` |
| Phase 7 | `feat: implement admin dashboard and management` |
| Phase 8 | `feat: integrate payment abstraction, reviews, and inquiries` |
| Phase 9 | `test: add comprehensive unit, integration, and security tests` |
| Phase 10 | `docs: finalize Docker and Render deployment configuration` |

---

## 4. Safety Rules

1. **Never commit** `.env`, passwords, API keys, `target/`, IDE personal files, or database dumps containing PII.
2. **Never force-push** (`git push --force`) to `main`.
3. **Never rewrite history** of shared commits.
4. Keep all secrets and local-only notes out of version control using `.gitignore`.
