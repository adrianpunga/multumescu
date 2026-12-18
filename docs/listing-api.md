# Listing REST API

## Endpoint reference

`POST /api/v1/listings` is the proposed reference for future endpoints.
The controller validates `ListingRequest`, converts it to `ListingData` and calls
`ListingUseCases`. The transaction decorator delegates to `ListingService`.
The domain model enforces its invariants and the JPA adapter writes through
Spring Data. The controller maps the result to `ListingResponse` and returns
`201 Created` with `Location` and the initial `ETag`. Validation failures use
`400 Bad Request` with field errors in a ProblemDetail response.

| Boundary | Reference coverage |
| --- | --- |
| Domain | `ListingServiceTest` checks creation with server identity and time, and rejection of a negative price. |
| MVC | `ListingControllerTest` checks a blank title, the error response and that validation prevents the service call. |
| Persistence | `DatabaseInitializationIT` exercises the adapter's create/read round trip with PostgreSQL and Liquibase. |
| HTTP | `ListingApiIT` exercises the CRUD lifecycle and malformed or invalid creation input. |
| Acceptance | [Create listing feature](../exposition/src/test/resources/features/listing/create_listing.feature) covers creation and retrieval, blank title and negative price. Rejected requests leave the catalog empty. |

The [manage listing feature](../exposition/src/test/resources/features/listing/manage_listing.feature)
covers sorted pagination, retrieval by ID, updating with an ETag, rejection of a
stale update, and deletion followed by a 404 response.

Run `./mvnw.cmd test` with JDK 25 for domain and MVC tests. Run
`./mvnw.cmd verify` with a working Docker-compatible API for the full suite.
The Cucumber scenario report is `exposition/target/cucumber/listing.xml`.
See [ADR-0005](arch-decisions/doc/adr/adr-0005-use-listing-creation-as-endpoint-reference.md)
for the proposed testing and design convention.

## Scope and structure

The catalog supports public reads and session-authenticated writes. An authenticated
account owns every listing it creates. Only that account may replace or delete the
listing. Photo uploads, wallets, purchases and delivery workflows remain pending.

The module dependency direction is `exposition -> domain <- infrastructure`.
Exposition loads infrastructure only at runtime. Domain owns the immutable Listing,
the repository/use-case interfaces and core ListingService. Infrastructure maps
ListingEntity to/from that model and wraps complete use cases with Spring
transactions. Exposition validates transport inputs and maps domain views to DTOs.
No entities or Spring Data Page types appear in the HTTP contract.

| Responsibility | Source |
| --- | --- |
| Domain rules | [Listing](../domain/src/main/java/dev/ipath/multumescu/listing/domain/Listing.java) |
| Core use cases | [ListingService](../domain/src/main/java/dev/ipath/multumescu/listing/application/ListingService.java) |
| Persistence port | [ListingRepository](../domain/src/main/java/dev/ipath/multumescu/listing/domain/ListingRepository.java) |
| Transactions | [TransactionalListingService](../infrastructure/src/main/java/dev/ipath/multumescu/listing/TransactionalListingService.java) |
| JPA adapter | [JpaListingRepository](../infrastructure/src/main/java/dev/ipath/multumescu/listing/persistence/JpaListingRepository.java) |
| HTTP endpoints | [ListingController](../exposition/src/main/java/dev/ipath/multumescu/listing/api/ListingController.java) |
| Input validation | [ListingRequest](../exposition/src/main/java/dev/ipath/multumescu/listing/api/ListingRequest.java) |
| Central error handling | [ApiExceptionHandler](../exposition/src/main/java/dev/ipath/multumescu/shared/api/ApiExceptionHandler.java) |

## Data contract

| Field | PostgreSQL type | Rules |
| --- | --- | --- |
| id | uuid | Server-generated, immutable |
| owner_id | uuid | Required, immutable foreign key to app_user, derived from the session |
| title | varchar(160) | Required, nonblank, trimmed |
| description | varchar(5000) | Required, nonblank, trimmed |
| category | varchar(80) | Required free-text category, nonblank, trimmed |
| item_condition | varchar(20) | NEW, LIKE_NEW, GOOD, FAIR, NEEDS_REPAIR |
| price_credits | bigint | Configured allowed value for writes; nonnegative historical values remain readable; API field is priceCredits |
| locality | varchar(120) | Required, nonblank, trimmed |
| version | bigint | Server-managed optimistic-lock version |
| created_at / updated_at | timestamptz | Server-managed UTC instants, microsecond precision |

The original Liquibase migration is
[0002-create-listing.sql](../infrastructure/src/main/resources/db/changelog/sql/0002-create-listing.sql).
The [initial catalog diagram](listing-schema.drawio) shows the schema before the owner relation.
It includes checks for required text, condition, price and version and an index
supporting the default creation-time order. The original marketplace diagram
remains a broader proposal; this table is the implemented subset and uses free-text
category until taxonomy management is defined.

## Browser authentication

Navigate to `/oauth2/authorization/google` to sign in. On successful sign-in, the browser returns to the catalog. GET /api/v1/auth/me returns the local account ID.
Use `GET /api/v1/auth/csrf` to obtain the header name and token for writes. Request
a new token after sign-in or logout. Sign out with `POST /api/v1/auth/logout`
and a valid CSRF header. Successful sign-out returns 204.

Anonymous writes return 401. Authenticated writes with an invalid or missing CSRF
token return 403. Updates and deletes by another account also return 403. The
listing request DTO accepts only editable listing fields.

## Routes

| Method | Path | Success |
| --- | --- | --- |
| POST | /api/v1/listings | 201, body, Location and ETag |
| GET | /api/v1/listings/{id} | 200, body and ETag |
| GET | /api/v1/listings | 200, paginated body |
| PUT | /api/v1/listings/{id} | 200, replacement body and new ETag |
| DELETE | /api/v1/listings/{id} | 204, empty body |

Changes to a purchased or delivered listing, including photo changes and deletion, return 409. A cancelled purchase allows editing again.

PUT replaces all editable fields. Both PUT and DELETE require `If-Match` containing
one quoted numeric ETag from the latest response, for example `"0"`. Wildcards,
weak ETags and multiple tags are not supported. Unknown resource IDs return 404;
missing If-Match returns 428 before the lookup. A stale version returns 412 and
leaves stored data unchanged. Concurrent writes are also checked by JPA's versioned
UPDATE/DELETE, not only an application lookup.

List query parameters: `page=0`, `size=20`, `sort=createdAt`, `direction=DESC`.
Page is zero-based, 0..100000; size is 1..100. Sort allows createdAt, updatedAt,
priceCredits and title; direction allows ASC or DESC. UUID ascending is appended
as a deterministic tie-breaker. Offset pages can shift under concurrent inserts;
this is not snapshot/cursor pagination. Out-of-range pages return empty content.

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

## Example requests

After signing in, run these requests from a page on the Multumescu origin. The
browser attaches the session cookie. Use the returned Location and latest ETag.

```javascript
const csrf = await fetch("/api/v1/auth/csrf").then(response => response.json());
const headers = {
  "Content-Type": "application/json",
  [csrf.headerName]: csrf.token
};
const listing = {
  title: "Chair",
  description: "A sturdy used chair",
  category: "Furniture",
  condition: "GOOD",
  priceCredits: 20,
  locality: "Bucharest"
};
const created = await fetch("/api/v1/listings", {
  method: "POST", headers, body: JSON.stringify(listing)
});
const location = created.headers.get("Location");
const updated = await fetch(location, {
  method: "PUT",
  headers: { ...headers, "If-Match": created.headers.get("ETag") },
  body: JSON.stringify({ ...listing, priceCredits: 15 })
});
await fetch(location, {
  method: "DELETE",
  headers: { ...headers, "If-Match": updated.headers.get("ETag") }
});
```


## Validation and errors

Jakarta Validation checks request DTOs and query parameters. Immutable domain
constructors protect invariants beyond HTTP, and SQL constraints protect storage.
Jackson 3 rejects fractional integer prices, unknown fields, overflow and numeric
enum ordinals. This prevents silently truncating a price or accepting client IDs.

Errors use `application/problem+json` (RFC 9457), including type, title, status,
detail and instance. Body and query validation add `errors` entries with field and
message; rejected values are not echoed. For example:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed.",
  "instance": "/api/v1/listings",
  "errors": [{"field": "title", "message": "must not be blank"}]
}
```

Malformed JSON/invalid values: 400; missing listing: 404; unsupported method: 405;
storage conflict: 409; stale version: 412; missing version precondition: 428;
unexpected failure: 500 with a generic client message and server-side logging.
Validation field-error order is not part of the contract. Do not map every internal
validation failure to a client mistake or expose SQL/exception internals.

Spring primary references: [MVC validation](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-validation.html)
and [ProblemDetail](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-ann-rest-exceptions.html).

## Verification

From the project root with JDK 25 and a working Docker-compatible API:

```powershell
./mvnw.cmd clean verify
```

Domain unit tests exercise identity/time, invariants, missing items and stale-write
rejection. Exposition integration tests run the real HTTP server, production
Liquibase migrations, JPA and PostgreSQL. They cover CRUD, pagination, field and
parameter validation, malformed input, conditional writes, concurrent updates and
SQL constraint enforcement. No H2 substitution or silent Docker skip is used.

## Listing photos

[ADR-0007](arch-decisions/doc/adr/adr-0007-store-listing-photos-on-local-volume.md)
records the storage and cover rules. Migration 0005 creates the ordered metadata
table. Files use the configurable multumescu.photos.directory path, which defaults
to ./listing-photos. Compose mounts a persistent volume at that location.

| Method | Path relative to /api/v1/listings/{listingId}/photos | Access |
| --- | --- | --- |
| POST | / | Owner, multipart part named file and a CSRF token |
| GET | / | Public, ordered gallery metadata |
| GET | /cover | Public, thumbnail of the first photo |
| GET | /{photoId} | Public, JPEG rendition |
| GET | /{photoId}/thumbnail | Public, smaller JPEG rendition |
| PUT | /{photoId}/cover | Owner, makes the selected photo first, returns 204 |
| DELETE | /{photoId} | Owner, removes one photo, returns 204 |

Uploads accept JPEG and PNG up to 10 MB and 24 megapixels. A listing can have
up to eight photos. The app writes JPEG renditions with a maximum edge of
2,000 pixels and 480 pixels respectively. Successful uploads return 201 with
the image Location, photo ID, position, image URL and thumbnail URL.

Listing responses include coverPhotoUrl. The URL is stable across gallery
changes and returns 404 until a photo exists. Use a placeholder on 404.
Deleting a photo or listing removes its metadata and triggers file cleanup after commit. When the cover is deleted, the next photo becomes the cover. All photo mutations require a CSRF token.

## Catalog search and filters

Optional parameters for GET /api/v1/listings combine with AND and apply before
sorting and pagination.

| Parameter | Match |
| --- | --- |
| q | Literal substring in the title or description, up to 160 characters |
| category | Exact category after trimming, up to 80 characters |
| locality | Exact locality after trimming, up to 120 characters |
| condition | Exact item condition enum value |
| minPriceCredits | Inclusive nonnegative minimum |
| maxPriceCredits | Inclusive nonnegative maximum |

Text matching ignores case and accents using the PostgreSQL unaccent extension.
Blank text parameters are ignored. An inverted price range returns 400.

Example: /api/v1/listings?q=scaun&category=Mobilier&locality=Bucuresti&maxPriceCredits=20

## My listings

GET /api/v1/listings/mine returns only listings owned by the authenticated
account. It accepts the same page and size limits as the catalog and sorts
newest first, with the listing ID as a stable tie-breaker. The response uses the
same paginated listing shape, including the version used for conditional writes.
Anonymous requests return 401.

## Catalog categories

The UI shares one category selector across publishing, editing and filtering.
Migration 0007 maps Mobilier to Furniture and Toy to Toys & Games. The API
accepts both legacy names for writes and filters. Other existing category
values remain available when editing their listings.

## Favorites

All favorites routes require authentication. GET /api/v1/favorites returns the
current account's saved listings, newest save first, with page and size
parameters. GET /api/v1/favorites/{listingId} returns the saved state.

PUT /api/v1/favorites/{listingId} saves an existing listing and DELETE removes
the save. Both operations are idempotent and return 204 on success. PUT returns
404 for a missing listing. Deleting a listing removes its favorite records.

## Fixed listing values

New listings and full listing updates accept the configured values returned by
GET /api/v1/listing-price-options. Defaults are [0, 10, 50, 100, 500]; zero means
free. The endpoint is public and returns a numeric JSON array with Cache-Control:
no-store. The same immutable domain policy validates writes and supplies metadata
for catalog chips and publish/edit dropdowns.

Configure the CSV string MULTUMESCU_LISTING_ALLOWED_PRICES=0,10,50,100,500
(or multumescu.listing.allowed-prices as a CSV scalar) and restart the application.
The list must include zero and contain unique nonnegative JavaScript-safe integers.
It is deployment configuration, not an additional administrator screen.

Unsupported writes return 400 application/problem+json with errors identifying
priceCredits and allowedPrices listing current values. Ownership/version checks
still precede price validation on updates. A rejected creation creates neither
a listing nor a publication reward.

Existing nonnegative values such as 20 are not rewritten. Reads, numeric min/max
search bounds, checkout and previous transaction amounts remain compatible.
Editing a legacy listing requires choosing an allowed replacement before saving;
photo management does not. Forms preserve their other fields when reloading
options after a stale-policy rejection. See ADR-0026 for the scoped pricing change.

The dropdown presentation uses numeric options with a filled heart beside the
control, matching catalog filters. Selecting zero shows a separate free-value
explanation; the currency label remains associated with the native select.

The price field now encloses its displayed number and coral heart in one compact
border, sharing the filter heart color token, 15px icon and 5px number/icon gap.
An overlaid native select retains the label, keyboard and required validation.
The decorative display is aria-hidden and the wrapper shows a focus indicator.
