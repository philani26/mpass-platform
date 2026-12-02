# Orbit

Orbit is a mobile platform as a service (mPaaS): a public website, the account flow, and an admin console for running a
super app's catalogue of mini apps. It is a rebuild of the original mPaaS portal at mpaas.seedinc.co.za.

| Folder | What | Stack |
|---|---|---|
| `orbit-api/` | REST API | Java 21, Spring Boot 3.3, Spring Security (JWT), JPA, Flyway, PostgreSQL |
| `orbit-portal/` | Website + console | Angular 17 (standalone), Bootstrap 5.3, Bootstrap Icons |

## What it does

- **Public site**: home, What is Orbit, How it works, Benefits, Developer docs, Contact (saved as an enquiry), Terms, Privacy.
  The home page shows the live catalogue (published mini apps and the latest release) from `GET /public/catalogue`;
  no figures on the site are invented.
- **Accounts**: Register (first name, surname, e-mail, contact number, password + confirmation), Login,
  Forgot username (`/reset-login` e-mails the username and a one-time link), Update password (`/update-password/:otp`), Profile.
  A new developer creates their company from the dashboard (`POST /users/profile/company`) or is added by an administrator.
- **Console** (roles: `ADMIN` runs the platform; `DEVELOPER` works on their company's mini apps):
  - **Mini apps**: logo, description, contact, company, repository/branch/install/build/output settings, write-only repository
    access token, SDK API key (copy / rotate).
  - **Versions**: drafts with display title, release notes, mode (development/production) and announce-by app push / e-mail /
    SMS / WhatsApp; `.zip` package upload; publish (archives the previous published version, notifies the company's users);
    archive; builds from the repository (queued for a build agent, see below).
  - **Analytics**: event explorer, funnels (optionally within one session), weekly retention cohorts.
  - **Usage report**: downloads and opens per month, per day and per mini app.
  - **Companies**, **Users** (admin), **Templates** (notification texts with `{{placeholders}}`; "required" ones cannot be
    deleted), **Messages** (broadcast to everyone / a company / a mini app's company on one channel), **Holidays**,
    **Social platforms** and **posts**, **Enquiries** from the Contact page, **Dashboard**.

## Run it locally

### 1. Database

Create an empty PostgreSQL database (Flyway creates the tables on first start):

```sql
CREATE DATABASE orbit;
```

### 2. API (`orbit-api`, port 8090)

Needs **JDK 21** (`JAVA_HOME` must point to it — Maven uses `JAVA_HOME`, not the `java` on your PATH).

```bash
cd orbit-api
set DB_URL=jdbc:postgresql://localhost:5432/orbit
set DB_USERNAME=postgres
set DB_PASSWORD=<your password>
mvn spring-boot:run
```

On first start it creates an administrator (`ADMIN_EMAIL` / `ADMIN_PASSWORD`, default `admin@orbit.local` / `ChangeMe!123` —
change it). OpenAPI docs: <http://localhost:8090/orbit-api/docs>.

| Variable | Default | Meaning |
|---|---|---|
| `PORT` | `8090` | HTTP port (context path `/orbit-api`) |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | local `orbit` / `postgres` / `postgres` | Database |
| `JWT_SECRET` | dev value | HMAC key for API tokens (≥ 32 chars). **Set it in every real environment.** |
| `JWT_TTL_MINUTES` | `480` | Token lifetime |
| `CORS_ORIGINS` | `http://localhost:4200` | Browser origins allowed to call the API directly |
| `STORAGE_DIR` | `./data/uploads` | Uploaded images and mini app packages |
| `MAX_UPLOAD_SIZE` | `50MB` | Upload limit |
| `RESET_PASSWORD_URL` | `http://localhost:4200/update-password/{otp}` | Link in the reset e-mail |
| `RESET_OTP_TTL_MINUTES` | `30` | Reset link lifetime |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | see above | First administrator |

### 3. Portal (`orbit-portal`, port 4200)

```bash
cd orbit-portal
npm install
npm start          # ng serve; proxies /orbit-api to http://localhost:8090 (proxy.conf.json)
```

Open <http://localhost:4200>. `npm run build` produces `dist/orbit-portal/browser`; in production serve it and the API from
the same origin (reverse-proxy `/orbit-api` to the API) or set `CORS_ORIGINS`.

## Tests

```bash
cd orbit-api && mvn test     # API integration tests on in-memory H2 (no PostgreSQL needed)
cd orbit-portal && npx ng build
```

The API tests cover the account flow (register, validation, login, profile, reset link), roles and company scoping, the mini
app → version → package → publish → download → usage path, analytics (events, funnel, retention) and the admin content
modules.

## Integration points

- **Notifications** — `Notifier` sends e-mail / SMS / push / WhatsApp. The default `LoggingNotifier` only logs; add a `@Primary`
  `Notifier` bean that calls your providers.
- **Build agent** — `POST /versions/{id}/builds` queues a build. A build agent (an administrator account) polls
  `GET /builds?status=QUEUED`, clones `repositoryUrl`@`branch` with the mini app's access token, runs the install and build
  commands, zips `outputDir`, uploads it with `POST /versions/{versionId}/package`, and reports progress with
  `PUT /builds/{id}` `{status: RUNNING|SUCCEEDED|FAILED, log}`. Running untrusted build commands belongs in an isolated agent,
  not in the API process, which is why the API only queues.
- **Mini app SDK** — with the mini app's key in `X-Api-Key`: `POST /version-usage {versionNumber, installId}` when the super app
  opens a version, `POST /events {events: [{name, installId, sessionId, screen, properties}]}` for analytics. The super app
  downloads published packages from `GET /downloads/{versionId}?installId=`.
