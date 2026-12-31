<p align="center">
  <a href="README.md">🇨🇳 简体中文</a> · <a href="README_EN.md">🇺🇸 English</a>
</p>

# DopaSteam

<p align="center">
  <img src="screenshot/home-desktop.png" alt="DopaSteam storefront home page" width="860" />
</p>

<p align="center">
  <a href="https://github.com/10086ggqq/DopaSteam/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-MIT-yellow.svg" alt="License: MIT" /></a>
  <a href="https://github.com/10086ggqq/DopaSteam/stargazers"><img src="https://img.shields.io/github/stars/10086ggqq/DopaSteam?style=social" alt="GitHub Stars" /></a>
  <a href="https://github.com/10086ggqq/DopaSteam/forks"><img src="https://img.shields.io/github/forks/10086ggqq/DopaSteam?style=social" alt="GitHub Forks" /></a>
  <img src="https://img.shields.io/badge/Spring%20Boot-4.2.1-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot 4.2.1" />
  <img src="https://img.shields.io/badge/Vue-3.5-4FC08D?logo=vuedotjs&logoColor=white" alt="Vue 3.5" />
  <img src="https://img.shields.io/badge/JDK-17+-EA2D2E?logo=openjdk&logoColor=white" alt="JDK 17+" />
</p>

> A full-stack, Steam-style game storefront built for learning: browse real Steam listings, fill a cart, walk through a two-step checkout, and complete a **simulated** purchase — no real money involved, ever.

## About the Project

DopaSteam recreates the Steam shopping experience end to end. The frontend is a Vue 3 single-page app that mirrors Steam's visual language — hero carousels, discount shelves, capsule grids, a dedicated two-step checkout page, and even the mobile bottom tab bar. The backend is a Spring Boot 4 REST API backed by MySQL and Redis, with game data and artwork pulled from Steam's public store.

Beyond the storefront itself, the project doubles as a practical reference for shipping a small web app responsibly: it ships with a hardened authentication/registration pipeline (rate limiting, anti-bot registration, trigger-enforced user caps), a passing automated security test suite, and a tuned deployment recipe for entry-level cloud VMs as small as **2 vCPU / 2 GiB**.

## Features

### Storefront & Purchase Flow

- [x] Steam-faithful home page: full-bleed hero carousel, paginated discount shelves, capsule grids, category panels, and tabbed ranking lists (new & trending / top sellers / upcoming)
- [x] faceted search by keyword, genre, tag, discounts-only, or free-to-play, with six sort orders and pagination
- [x] Game detail page with a screenshot gallery, review summary, popular user tags, and add-to-cart / wishlist actions
- [x] Cart with gift-vs-self purchase mode, linked with the wishlist, one-click remove and clear
- [x] A dedicated two-step checkout (Payment info → Review & purchase) styled after Steam's regional checkout, including a Steam points banner and subscriber-agreement checkbox
- [x] Simulated payment loop: pay → thank-you page → library → order history, with double-purchase protection

### Security

- [x] Login brute-force protection via Redis: an account locks for 10 minutes after 5 failed attempts, and an IP is throttled after 20 failures in 10 minutes; error messages are uniform to prevent account enumeration
- [x] Anti-bot registration: one new account per IP **and** per device fingerprint per month, capped at 200 users total — enforced both in the service layer and by a MySQL trigger
- [x] Trusts only the real socket IP (spoofed `X-Forwarded-For` is ignored), and sessions are header-only so cookies never carry the auth token (no CSRF surface)
- [x] All queries use prepared-statement bindings with a whitelist for sort fields; admin endpoints are role-gated and return 403 for regular users
- [x] Passes a 23-case automated security suite covering SQL injection, privilege escalation, XSS, CSRF, path traversal, and information disclosure ([full report](SECURITY_REPORT.md))

### Mobile & Operations

- [x] Mobile-first layout below 900px: Steam-mobile-style top bar (cart badge / search / avatar menu), slide-down site menu, and a fixed bottom tab bar
- [x] Horizontal carousels and shelves support touch swiping, mouse dragging with pointer capture, inertia scrolling, and a draggable progress bar
- [x] Tuned for a 2 vCPU / 2 GiB VM: slimmed list payloads, HTTP gzip, a 30-second home cache — the Java process idles at roughly **276 MB RSS**
- [x] One-command cloud deployment: `install.sh` installs Java / MySQL / Redis / Nginx, applies low-memory tuning, and registers a systemd service

## Getting Started

### Prerequisites

| Dependency | Version |
| --- | --- |
| JDK | 17 or newer |
| MySQL | 8.0 (MariaDB 10.6+ works too) |
| Redis | 6.0+ |
| Node.js | 18.0+ (20 LTS recommended) |
| Maven | 3.8+ (or just run from your IDE) |

### 1. Clone the Repository

```bash
git clone https://github.com/10086ggqq/DopaSteam.git
cd DopaSteam
```

### 2. Initialize the Database

A single script creates everything on a fresh database — the `user` table, all business tables, the 200-user trigger, and 86 seeded games:

```bash
mysql -u root -p < deploy/init-db.sql
```

### 3. Configure and Start the Backend

```bash
# Create your local config from the template (it is git-ignored, so real passwords never leave your machine)
copy src\main\resources\application-dev.example.yml src\main\resources\application-dev.yml
# Open application-dev.yml and set DB_PASSWORD to your local MySQL password

# Start the backend on port 8080 (API prefix /api)
mvn spring-boot:run
```

> You can also run `DemoApplication` straight from your IDE. Keep MySQL and Redis running; credentials can alternatively be provided via the `DB_PASSWORD` and `REDIS_PASSWORD` environment variables.

### 4. Start the Frontend

```bash
cd Frontend
npm install
npm run dev
```

Then open <http://127.0.0.1:5173> (the dev server proxies `/api` to the backend on port 8080). Demo account: `zhangsan` / `123456`.

> **Artwork note:** the `asset/` image directory is intentionally not in Git (size + copyright). If the pages have no images after cloning, run `node tools/fetch-steam-assets.mjs` to re-fetch artwork and regenerate the seed data from Steam's public endpoints.

## Tech Stack

| Technology | Purpose | Version |
| --- | --- | --- |
| Java | Backend runtime | 17+ |
| Spring Boot | Web framework, validation, transactions | 4.2.1 |
| MyBatis-Plus | ORM and pagination plugin | 3.5.19 |
| Sa-Token | Authentication and role-based access | 1.46.0 |
| MySQL | Primary datastore | 8.0 (MariaDB 10.6+ compatible) |
| Redis | Session store and rate limiting | 6.0+ |
| Hutool | BCrypt hashing and utilities | 5.8.16 |
| Vue 3 | Frontend framework (Composition API) | 3.5 |
| Vite | Frontend build tooling and dev server | 6 |
| Pinia | Frontend state management | 2.x |
| Vue Router | Routing and auth guards | 4.x |

## Project Layout

```text
DopaSteam/
├── Frontend/                       # Vue 3 + Vite SPA (decoupled from the backend)
│   ├── src/
│   │   ├── components/             # GlobalHeader / StoreFooter / PriceBlock / checkout header
│   │   ├── pages/                  # Home, detail, cart, checkout, library, orders...
│   │   ├── stores/                 # Pinia store (session state and header badges)
│   │   ├── api/                    # Axios wrapper and endpoint definitions
│   │   ├── directives/             # v-h-scroll: touch + mouse-drag + inertia horizontal scrolling
│   │   ├── composables/            # useIsMobile and other composables
│   │   ├── utils/                  # Price formatting, device fingerprint (Canvas/WebGL hash)
│   │   ├── styles/                 # Steam-flavored design tokens and global styles
│   │   └── router/                 # Route table with auth guards
│   ├── public/                     # Static assets (icons)
│   └── vite.config.js              # Dev proxy: /api → 127.0.0.1:8080
├── src/main/java/com/example/demo/
│   ├── controller/                 # REST endpoints (user / game / cart / wishlist / order)
│   ├── service/                    # Business logic: rate limiting, home cache, payment validation
│   ├── mapper/                     # MyBatis-Plus mappers
│   ├── entity/                     # Database entities
│   ├── config/                     # Sa-Token filter, CORS whitelist, Redis, pagination plugin
│   ├── handler/                    # Sanitized global exception handling, field auto-fill
│   └── common/                     # Unified Result response wrapper
├── src/main/resources/
│   ├── sql/                        # schema.sql / data.sql (86 seeded games)
│   └── application*.yml            # Shared / dev / prod configuration
├── tools/                          # Data fetcher, smoke tests, registration & security test suites
├── deploy/                         # One-command cloud deployment (install.sh / init-db.sql / Nginx conf)
├── asset/                          # Steam game artwork (downloaded locally, not in Git)
├── screenshot/                     # Running-project screenshots
└── SECURITY_REPORT.md              # Security test & remediation report (23/23 passing)
```

## Screenshots

<table>
  <tr>
    <td width="50%"><img src="screenshot/cart-desktop.png" alt="Desktop shopping cart" /><p align="center">Desktop cart</p></td>
    <td width="50%"><img src="screenshot/checkout-review.png" alt="Checkout review step" /><p align="center">Two-step checkout — Review &amp; purchase</p></td>
  </tr>
  <tr>
    <td width="50%"><img src="screenshot/purchase-success.png" alt="Purchase success page" /><p align="center">Simulated payment completed</p></td>
    <td width="50%"><img src="screenshot/home-mobile.png" alt="Mobile home page" /><p align="center">Mobile home (horizontal carousel)</p></td>
  </tr>
  <tr>
    <td colspan="2"><img src="screenshot/cart-mobile.png" alt="Mobile cart" /><p align="center">Mobile cart (single-column stack)</p></td>
  </tr>
</table>

## License

The code in this repository is released under the [MIT License](LICENSE).

> **Asset disclaimer:** game artwork, titles, descriptions, and prices shown in the UI are fetched from the public Steam store and remain the property of Valve Corporation and their respective publishers. They are provided for local learning and demonstration only — do not use this project commercially.

## Contributing

Issues and pull requests are welcome!

**Opening an issue** — please pick the matching type and include:

- Bug report: steps to reproduce, expected vs. actual behavior, your environment (JDK / Node / MySQL versions), and console output if available
- Feature request: the use case you have in mind and the interaction you'd like to see

**Submitting a pull request:**

1. Fork the repository to your own account
2. Create a feature branch off `main`: `git checkout -b feat/your-feature`
3. Commit your changes (conventional commits preferred: `feat:` / `fix:` / `docs:`)
4. Push to your fork and open a pull request describing the change and how you tested it (screenshots appreciated)
5. Wait for review and address any feedback before merge

> Before submitting, make sure both `mvn -Dmaven.test.skip=true package` and `cd Frontend && npm run build` pass locally.
