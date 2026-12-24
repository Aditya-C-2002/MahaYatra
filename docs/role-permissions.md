# Role-Permission Matrix — MahaYatra

> All permissions are enforced **server-side** via Spring Security filter rules and `@PreAuthorize` / ownership checks in services — never solely by hiding UI links.

---

## 1. Roles

| Role | Description | Assignment Rule |
|---|---|---|
| `Anonymous` | Unauthenticated visitor | Default for unauthenticated HTTP requests |
| `ROLE_CUSTOMER` | Registered traveler | Automatically assigned on public `/register` (cannot choose role) |
| `ROLE_TRAVEL_AGENT` | Operations staff managing packages, itineraries, assigned bookings, inquiries | Assigned **only** by `ROLE_ADMIN` |
| `ROLE_ADMIN` | Full platform administrator | Bootstrapped via environment variables on first startup, or assigned by an existing `ROLE_ADMIN` |

---

## 2. Permission Matrix

| Feature / Route Group | Anonymous | Customer | Travel Agent | Admin |
|---|:---:|:---:|:---:|:---:|
| Browse public pages (`/`, `/about`, `/faq`, `/privacy-policy`, `/terms`) | ✅ | ✅ | ✅ | ✅ |
| Browse destinations & packages (`/destinations/**`, `/packages/**`) | ✅ | ✅ | ✅ | ✅ |
| Submit contact inquiry (`POST /contact`) | ✅ | ✅ | ✅ | ✅ |
| Register as customer (`/register`) | ✅ | — | — | — |
| Login / Forgot Password (`/login`, `/forgot-password`) | ✅ | — | — | — |
| Logout (`POST /logout`) | — | ✅ | ✅ | ✅ |
| Manage own profile & password (`/customer/profile/**`, `/customer/change-password`) | ❌ | ✅ (own) | ✅ (own) | ✅ (own) |
| Create booking & add travelers (`/customer/bookings/new`) | ❌ | ✅ | ❌ | ❌ |
| View own bookings & payments (`/customer/bookings/**`, `/customer/payments/**`) | ❌ | ✅ (own only) | ❌ | ❌ |
| Request booking cancellation | ❌ | ✅ (own only) | ❌ | ❌ |
| Initiate payment for own booking | ❌ | ✅ (own only) | ❌ | ❌ |
| Submit review for own booked package | ❌ | ✅ (own only) | ❌ | ❌ |
| View Agent Dashboard (`/agent/dashboard`) | ❌ | ❌ | ✅ | ✅ |
| Create / edit tour packages & itineraries (`/agent/packages/**`) | ❌ | ❌ | ✅ | ✅ |
| Manage destinations (`/agent/destinations/**`) | ❌ | ❌ | ✅ | ✅ |
| View & update assigned booking statuses (`/agent/bookings/**`) | ❌ | ❌ | ✅ (assigned) | ✅ (all) |
| Handle customer inquiries (`/agent/inquiries/**`) | ❌ | ❌ | ✅ | ✅ |
| View Admin Dashboard & reports (`/admin/dashboard`, `/admin/reports`) | ❌ | ❌ | ❌ | ✅ |
| Manage all users & assign roles (`/admin/users/**`, `/admin/roles/**`) | ❌ | ❌ | ❌ | ✅ |
| Manage travel agents (`/admin/agents/**`) | ❌ | ❌ | ❌ | ✅ |
| Deactivate destinations / packages | ❌ | ❌ | ❌ | ✅ |
| Manage hotel options | ❌ | ❌ | ❌ | ✅ |
| View all bookings & approve/reject cancellations (`/admin/bookings/**`) | ❌ | ❌ | ❌ | ✅ |
| Monitor all payments (`/admin/payments/**`) | ❌ | ❌ | ❌ | ✅ |
| Moderate reviews (`/admin/reviews/**`) | ❌ | ❌ | ❌ | ✅ |
| Spring Actuator `/actuator/health` | ✅ (public health only) | ✅ | ✅ | ✅ |
| All other `/actuator/**` endpoints | ❌ | ❌ | ❌ | ✅ |

---

## 3. Ownership & Anti-IDOR Rules

- A `ROLE_CUSTOMER` accessing `/customer/bookings/{bookingRef}` for another user's booking receives **403 Forbidden** (or **404 Not Found**).
- A `ROLE_TRAVEL_AGENT` updating a booking only succeeds if they are assigned to it (unless `ROLE_ADMIN`).
- Public registration DTO **does not even contain a `role` field**, making privilege escalation via mass-assignment impossible.
- Every state-changing request (`POST`) requires a valid **CSRF token** automatically embedded by Thymeleaf forms.
