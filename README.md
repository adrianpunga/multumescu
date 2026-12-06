# Multumescu


## Project skills

Accepted architectural decisions and the reusable ADR template are indexed in
[architectural decisions](docs/arch-decisions/README.md). The MADR skill manages
these records, their lifecycle and the ADR template.

Project-specific Codex skills live in `.agents/skills`. See [AGENTS.md](AGENTS.md)
for routing and current implementation facts. The skills cover architecture,
architectural decision records, PostgreSQL, Liquibase migrations, testing,
security, entity implementation, code review and Helm deployment guidance.

## Implemented foundation

- Java 25 and Spring Boot (versions managed in `pom.xml`).
- Spring Data JPA / Hibernate; Liquibase owns schema changes.
- PostgreSQL 18.6 for local development and integration tests.
- A `multumescu` application schema. Liquibase tracking tables remain in `public`.
- Three Maven modules and listing CRUD with validation, pagination, RFC 9457
  errors and ETag-based conditional writes. See [the API guide](docs/listing-api.md).
- Google sign-in with browser sessions, public catalog reads and owner-only listing updates and deletes.
- Photo galleries, catalog search and filters, illustrated categories, My listings and Favorites. See [the end-to-end design](docs/end-to-end-design.md).

## Local development

Requirements: JDK 25 and Docker with Docker Compose v2. On Windows, Docker Desktop
must be running with Linux containers enabled.

1. Copy `.env.example` to `.env` and replace the example password.
2. Set `JAVA_HOME` to your JDK 25 directory if your default Java is older.
3. Run from the project root:

```powershell
./mvnw.cmd install
./mvnw.cmd -pl exposition spring-boot:run "-Dspring-boot.run.profiles=local"
```

The first command builds all modules, runs tests and installs internal artifacts
locally. The second runs only the executable module. Maven is configured to use
the repository root as its working directory, so Compose finds `compose.yaml`.
The `local` profile starts PostgreSQL through Spring Boot's Compose integration.
Connection details are obtained from the container, including its password.
Compose reads `.env`; Spring Boot does not load `.env` as application configuration.
The database is published only on `127.0.0.1:5433` by default.
Set `POSTGRES_PORT` in `.env` to change it.

The named volume persists across application restarts. The `start-only` lifecycle
keeps the database running when the application exits. To stop it without deleting
data, use `docker compose down`. Do not delete the volume to apply migrations.
Changing initialization variables in `.env` does not change credentials in an
already initialized PostgreSQL volume.

The Compose database user is a PostgreSQL superuser for isolated local development
only. It is not a production permission model.

### Podman alternative

With an existing Podman installation, start its machine and use `podman compose
up -d postgres` after preparing `.env`. The Compose provider must be installed.
Then run the application without the `local` profile, setting `DB_PASSWORD` to
the password from `.env` (and `DB_URL` if you changed the port). This avoids Spring
Boot's requirement for a working `docker` executable in the automatic Compose
path. Use `podman compose down` to stop this database without deleting its volume.

Testcontainers requires a working Docker-compatible API connection. If Podman's
Windows API forwarding is unavailable, repair that integration before using
`verify`; merely having the Podman CLI installed is not sufficient. Do not expose
the engine API on a public network.

For a manually started database, the packaged executable can be run from the root:

```powershell
java -jar exposition/target/exposition-0.0.1-SNAPSHOT.jar
```

Supply DB_PASSWORD and any URL/user overrides in the environment. Packaged mode
does not rely on automatic Compose startup.

## Existing database / production

Without `local`, Compose is disabled. Supply `DB_URL`, `DB_USERNAME` and
`DB_PASSWORD` through the deployment environment. No database password is embedded
in application configuration. The localhost URL and username are development
fallbacks, not a production database configuration.

Liquibase runs automatically at startup and migration failures prevent startup.
Hibernate uses `ddl-auto: validate`, SQL script initialization is disabled, and
Open EntityManager in View is disabled. Timestamps exchanged through Hibernate
use UTC.

For production, provision the database and credentials outside the application.
Use a migration role with the required DDL permissions and an application role
with only the required runtime privileges. Spring Boot supports separate
`spring.liquibase.url`, `spring.liquibase.user`, and `spring.liquibase.password`
settings for migration credentials. For a separate migration deployment step,
run this packaged changelog before deploying the application and set
`SPRING_LIQUIBASE_ENABLED=false` on runtime instances. This pipeline and the
production role grants are not implemented yet.

Backups, restore verification and monitoring must be configured for the selected
production environment. PostgreSQL major upgrades require a planned data upgrade;
do not simply change the image major version against an existing volume.

## Migration conventions

The master changelog explicitly includes ordered YAML files under
`infrastructure/src/main/resources/db/changelog/changes`. Each changeset references SQL under
`sql`. Use descriptive, quoted IDs and small coherent changesets. Do not edit or
move changesets after distribution; add a new migration. Do not use `runOnChange`
for ordinary table migrations or `IF NOT EXISTS` to conceal unexpected schema
state. Reference data belongs in explicit migrations; demo data belongs in local
or test fixtures. Review destructive rollbacks before using them with real data.

The first migration creates the namespace; the second creates `multumescu.listing`.
The third creates `multumescu.app_user` and the fourth requires a listing owner.
Hibernate validates the entity mappings. Later migrations add photos, favorites,
reservations, wallet entries, notifications, chat, credit rules and email credentials.
See the [domain model](docs/end-to-end-design.md) for the current implementation.

## Verification

```powershell
./mvnw.cmd verify
```

Failsafe runs `*IT` tests against a disposable PostgreSQL container with the
production changelog. Docker is required; unavailable Docker causes a failure,
not a skipped test. Tests do not connect to the local application database.
Domain unit tests cover core rules. MVC slice tests verify the HTTP boundary
with a mocked use case. Exposition integration tests verify actual
HTTP CRUD, validation, pagination, conditional/concurrent writes, SQL constraints,
JPA startup and repeat migration execution. Future credit workflows require their
own concurrency and rollback tests.

The Cucumber acceptance suite runs under Failsafe against the real HTTP server.
See the [listing creation reference](docs/listing-api.md#endpoint-reference) for
its Gherkin scenarios, coverage and report path.

`./mvnw.cmd -DskipTests package` compiles and packages without running tests; it
does not establish that database initialization works.

## Google sign-in and listing ownership

[ADR-0006](docs/arch-decisions/doc/adr/adr-0006-google-login-and-listing-ownership.md)
records the responsive web sign-in and listing ownership decision. Liquibase
creates the account table, and the PostgreSQL account adapter resolves an
external identity to a stable local account ID. The `google` Spring profile
enables OAuth2 Login. Without it, anonymous catalog
reads work and listing writes require an authenticated session.

In Google Cloud, create an OAuth client of type **Web application** and register
the exact redirect URI `{origin}/login/oauth2/code/google`. For loopback
development use `http://localhost:8080/login/oauth2/code/google`. Set
`GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` in the process environment, then
activate the profile with `SPRING_PROFILES_ACTIVE=google` for a manually started
database or `local,google` for Spring-managed Compose. Use HTTPS for deployment.
If the browser rejects Secure cookies on loopback HTTP, set
`SERVER_SERVLET_SESSION_COOKIE_SECURE=false` for that local process only.

Start login by navigating to `/oauth2/authorization/google`. The backend redirects
to the catalog after successful sign-in. Call `GET /api/v1/auth/csrf`
after login and send its token using the returned header name with every mutation,
including `POST /api/v1/auth/logout`. See the [HTTP contract](docs/listing-api.md).

Migration 0004 requires an empty listing table. If an environment has listings,
assign ownership through an explicit data migration before applying this release.

## Persistent Compose test deployment

Prepare the ignored .env file with POSTGRES_PASSWORD. Run:

```powershell
docker compose -f compose.yaml -f compose.app.yaml up -d --build
```

On a Podman host, replace docker compose with podman compose. The API is
published at http://localhost:18080 by default. PostgreSQL uses the named
postgres_data volume. Use the same Compose files for subsequent updates.

To enable Google sign-in, add MULTUMESCU_PROFILES=google, GOOGLE_CLIENT_ID and
GOOGLE_CLIENT_SECRET to .env. Register
http://localhost:18080/login/oauth2/code/google for the default port. For
loopback HTTP only, MULTUMESCU_SECURE_COOKIE=false permits a session cookie
without the Secure attribute. Re-run the Compose command after changing .env.

### Local administrator

Set MULTUMESCU_PROFILES=local-test, MULTUMESCU_ADMIN_EMAIL and
MULTUMESCU_ADMIN_PASSWORD in the ignored .env file, then recreate the app.
Use a password of 12–128 characters. Sign in through the regular email form.
Restarting with a different password updates the configured administrator.
### Listing photo volume

Compose stores listing photos and thumbnails in the listing_photos volume.
Back it up alongside postgres_data. A standalone application can set
MULTUMESCU_PHOTOS_DIRECTORY to a writable persistent directory. The upload
and read contract is documented in docs/listing-api.md.

## Frontend

The React, TypeScript and Vite application lives under frontend/. The Docker
build compiles the UI and packages it with the Spring Boot application.
Open http://localhost:18080/ after running the Compose deployment.

For frontend development, run npm ci and npm run dev from frontend/.
Vite proxies API requests to the local backend on port 18080. For Google
sign-in, use the Compose URL, which serves the UI and callback together.

### Catalog search migration

Migration 0006 installs PostgreSQL unaccent in the public schema. The
Liquibase role must have permission to create the extension. Catalog search
uses literal substring matching and applies filters before pagination.

## Jenkins CI/CD

See [Jenkins and Compose deployment](docs/jenkins-compose.md) for the local agent and Ubuntu VM setup.

## External desktop test access

See [Cloudflare Tunnel deployment](docs/desktop-tunnel.md) for publishing the
existing Podman application at tester.multumescu.ro. The optional
compose.public.yaml overlay enables HTTPS proxy settings; domain authorization,
DNS activation and public verification remain required.

## Profile contact email

Google login requests openid, profile and email. Existing sessions that lack email
need a new Google sign-in to populate it automatically. The profile form also
accepts an editable contact email without confirmation at this stage. It remains
separate from the verified login identity and password-recovery destination.
Profile PUT requires email, firstName and lastName; phone and address stay optional
for publication. The complete-profile reward is still awarded at most once.
See ADR-0025 for the identity/contact boundary and migration consequences.

## Listing values

Publish/edit forms and exact-value catalog filters use the public
/api/v1/listing-price-options endpoint. Defaults are 0, 10, 50, 100, 500 credits.
Set MULTUMESCU_LISTING_ALLOWED_PRICES as a comma-separated scalar to configure
options after restart. The API enforces the same list. Historical prices remain
unchanged until editing, when an allowed value is required. See ADR-0026 and
[the listing API guide](docs/listing-api.md#fixed-listing-values).

## Privacy requests

The public data-deletion page prepares requests for the monitored contact mailbox.
See [privacy and data deletion](docs/privacy-and-data-deletion.md) for the manual
processing workflow, public terms/privacy/cookie pages and operational responsibilities.
