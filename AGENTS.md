# Multumescu project guidance

## Architectural decisions

Consult the [decision index](docs/arch-decisions/README.md) and relevant ADRs when
work affects architectural choices. Use the MADR skill to record significant new
decisions or supersessions. Keep proposals, accepted choices and implementation
distinct. When the MADR skill applies, follow its required context review and
ADR workflow.

## Language and scope

- Use English for code, database names, diagrams, comments, documentation and skills.
  Conversation with the user is in Romanian unless requested otherwise.
- Multumescu is a marketplace using internal Credits credits. Marketing initially
  emphasizes recirculation and donation; it does not impose an item-value ceiling.
- Configurable publication/welcome/profile awards, fixed listing write values and
  direct checkout/receipt/refund rules are implemented and recorded in ADRs.
  Credit purchase/transfer/redemption, shipping, returns, sponsorship and dispute
  policies remain open. Do not treat proposals as agreed requirements.
- `docs/end-to-end-design.md` describes the current implementation;
  `docs/multumescu-schema.drawio` is an archived proposal, not the implemented database.

## Current implementation

- Three Maven modules: framework-independent `domain`, persistence/transactions
  in `infrastructure`, and Spring MVC HTTP/bootstrapping in `exposition`. Base
  package: `dev.ipath.multumescu`. See ADR-0003.
- Java 25; Spring Boot 4.1.2; Spring Data JPA with Hibernate; PostgreSQL 18.6;
  Liquibase with YAML changesets referencing SQL. Check actual files before changes.
- Spring MVC is selected; Jersey was removed. Listing CRUD is exposed at
  `/api/v1/listings` using DTOs, validation, ProblemDetail and conditional writes.
- `multumescu.listing` and `multumescu.app_user` are implemented. Liquibase metadata is
  in `public`. Public reads and owner-only listing changes use Spring Security with
  Google sign-in and browser sessions (ADR-0006). Photos, account profiles, email authentication, credit awards, purchases,
  handover, notifications and private chat are implemented.
- Listing writes use one configured price policy (default 0, 10, 50, 100, 500).
  Forms and exact-value filters consume its public metadata endpoint. Historical
  prices remain readable/purchasable; full edits require an allowed value (ADR-0026).
- The Dockerfile and Compose application overlay support the persistent test stack.
  React/Vite sources live in frontend and the Docker build serves the bundle from Spring Boot.
  Jenkins/Compose CI is defined in `Jenkinsfile`; Actuator and Helm charts are pending.
- `README.md`, module POMs, `compose.yaml` and exposition application YAML are the operational
  source of truth. Update instructions when changing the implementation.

## Documentation policy

Keep repository documentation focused on the application: architecture decisions
in ADRs using the required template, and technical guides explaining current
implementation, configuration, deployment, verification and recovery. Preserve
historical decision intent, status and supersession links when editing ADRs.
Do not commit chat transcripts, session handoffs, agent progress reports, approval
logs, personal environment troubleshooting or discussion-based planning notes.
Write operational guides as reproducible instructions with placeholders for
secrets and machine-specific values, rather than a journal of actions performed.

## Relevant project skills

Read the skill relevant to the work, rather than loading every skill on every task.

| Work | Skill |
| --- | --- |
| Architectural decision records | [.agents/skills/madr-skill/SKILL.md](.agents/skills/madr-skill/SKILL.md) |
| Application structure and boundaries | [.agents/skills/arch-skill/SKILL.md](.agents/skills/arch-skill/SKILL.md) |
| PostgreSQL schema, types and queries | [.agents/skills/db-skill/SKILL.md](.agents/skills/db-skill/SKILL.md) |
| Database migration lifecycle | [.agents/skills/liquibase-skill/SKILL.md](.agents/skills/liquibase-skill/SKILL.md) |
| Test selection and execution | [.agents/skills/testing-taxonomy/SKILL.md](.agents/skills/testing-taxonomy/SKILL.md) |
| New entity or vertical feature | [.agents/skills/new-entity/SKILL.md](.agents/skills/new-entity/SKILL.md) |
| Authentication and account authorization | [.agents/skills/security-user-management/SKILL.md](.agents/skills/security-user-management/SKILL.md) |
| Requested code or merge review | [.agents/skills/merge-review/SKILL.md](.agents/skills/merge-review/SKILL.md) |
| Requested Helm/deployment work | [.agents/skills/helm-microservice-suite/SKILL.md](.agents/skills/helm-microservice-suite/SKILL.md) |

## Verification and environment

- Use the Maven wrapper with JDK 25. `./mvnw.cmd test` runs unit and MVC tests.
  `./mvnw.cmd verify` adds Failsafe `*IT` tests, including Cucumber acceptance
  scenarios. The endpoint reference is documented in [listing-api.md](docs/listing-api.md#endpoint-reference).
- PostgreSQL integration tests require a working Docker-compatible API and use
  disposable containers. Do not substitute H2 or silently skip unavailable tests.
- The local profile uses Spring Boot Docker Compose integration. Podman manual
  startup is documented in README. Verify Docker API connectivity before running
  PostgreSQL integration tests on a new host.
- Keep credentials outside tracked files. Do not copy application data, secrets
  or deployment identities from unrelated projects.
