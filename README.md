# Recipes

HTTP API for storing and searching recipes. The running process keeps its data in an in-memory H2 database. Liquibase owns the schema. Hibernate starts with `ddl-auto: validate` and fails startup when the entity and the changelog disagree.

The base configuration is the production-safe default. The `dev` profile turns on the H2 console, and loads sample rows. The `prod` profile adds ECS console logs.

## How to run
`gradlew.bat clean build`
`java -jar build\libs\Recipes-0.0.1-SNAPSHOT.jar`
or Run with Dev profile (with 5 sample recipes and H2 console)
`java -jar build\libs\Recipes-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev`

http://localhost:8080/swagger-ui/index.html

http://localhost:8080/api/recipes

See also `Docker` section below

## Architecture

#Highlights

- H2 in memory database: Chosen for fast, zero-setup execution and isolated testing. Leveraging JPA/Hibernate ensures database agnosticism, allowing a seamless transition to PostgreSQL or MySQL purely through configuration changes.
- Full-Text Search & Scalability Trade-off:
  For instruction text search, a case-insensitive SQL LIKE query via JPA Specifications was chosen to keep the application truly standalone and transactional with a single data store. While LIKE '%term%' triggers a full table scan and does not scale for large datasets, it is sufficient for the expected catalog size. In a high-volume production environment, this query layer can be evolved to PostgreSQL Full-Text Search (tsvector + GIN index) or offloaded to Elasticsearch/OpenSearch via an asynchronous event-driven pipeline (e.g., Transactional Outbox + Kafka).
- Authentication and user-specific ownership were intentionally omitted as they were not part of the explicit requirements. The API is designed as a single-tenant recipe catalog, though user isolation can be added in the future via Spring Security and a user_id foreign key on the Recipe entity.
- OneToMany relationship chosen between Recipes and Ingredients (instead of ManyToMany) because there is not an ingredient catalog and it's free format entry from the user (not normalized or rooted). Ingredients to Recipes relation would not work well and would be over-engineering with the current requirements and setup. 
- `spring.jpa.open-in-view` is false. A read loads `ingredients` inside the transaction through `@EntityGraph` on `findById` and `findAll(Specification, Pageable)`, then the service copies the list with `List.copyOf`. The copied list is detached from the persistence context.
- NumberOfServings returns recipes that serve at least this many people. (Search for 2 then recipes having servings more than 2 will return)
- Ingredient search works with Equality (case insensitive) not Starts with. Because otherwise a search with Chi would retrieve e.g. Chicken, Chili, Chickpea and that would not be so efficient.    

## API

The collection lives at `/api/recipes`, with no trailing slash. Bodies and JSON responses are `application/json`.

| Action | Mapping | Success |
| --- | --- | --- |
| Get one | `GET /api/recipes/{id}` | 200 `RecipeResponse` |
| Search | `GET /api/recipes/search` | 200 page of `RecipeResponse` |
| Add | `POST /api/recipes` | 201, `Location` ending in `/api/recipes/{id}` |
| Update | `PATCH /api/recipes` | 200 `RecipeResponse` |
| Delete | `DELETE /api/recipes/{id}` | 204, empty body |

Search is a GET. The request only reads data, and the filter fits in the query string. Repeat `inclusiveIngredients` and `exclusiveIngredients` once per value.
`page`, `size`, and `sort` use the same query string. The default page is 0, the default size is 20, and the default sort is `id` ascending. Page numbers are zero-based. Size is capped at 100.

Update is a partial patch. The id travels in the body. A null or omitted field stays as stored. A present field replaces that value, including an ingredient list, which is stored in the submitted order. The server assigns `createdDate` and `lastModifiedDate` when the insert or update statement runs. Later updates keep `createdDate`.

Add requires every field. Patch requires `id` and validates a field only when the client sends it.

| Field | Add | Patch, when present |
| --- | --- | --- |
| `ingredients` | 1 to 30 items; each item non-blank and at least 3 characters | Same item rules; an empty list is rejected |
| `instructions` | 3 to 1000 characters, not blank | 3 to 1000 characters, not blank |
| `numberOfServings` | Integer greater than zero | Integer greater than zero |
| `vegetarian` | Required boolean | Boolean |
| `id` | Absent | Required |

Omitted search parameters match every recipe.

Validation failures are one problem detail. The handler sorts the field errors, prefixes each with its field name, and joins them with a comma. The constraint message itself is only the remainder, such as `must not be blank`.

`RecipeResponse` is `id`, `ingredients`, `instructions`, `numberOfServings`, `vegetarian`, `createdDate`, `lastModifiedDate`. A search page is a `PagedModel`: `content` plus `page.number`, `page.size`, `page.totalElements`, and `page.totalPages`.

OpenAPI annotations on the controller are published by springdoc.

## Search


| Filter | Rule |
| --- | --- |
| `inclusiveIngredients` | Every listed value must equal one stored ingredient. Matching is case-insensitive and exact: `garlic` does not match `garam masala` or `garl`. Each value is an `exists` subquery, so a recipe must contain all of them. |
| `exclusiveIngredients` | The same match, negated. A recipe is removed when it contains any listed value. |
| `instructionSearchText` | Case-insensitive contains. `\`, `%`, and `_` are escaped with `\` and that escape character is passed to `like`, so they match as plain text. |
| `numberOfServings` | `>=` the requested value. |
| `vegetarian` | Equality. |

A null filter, a blank instruction string, a blank ingredient, a null ingredient entry, and a `numberOfServings` below 1 add no predicate. Those requests behave as if the filter were omitted.

Ingredient equality, vegetarian, and servings can use `idx_recipe_ingredient_ingredient`, `idx_recipe_vegetarian`, and `idx_recipe_number_of_servings`. Instruction search is a `LIKE` with a leading `%`, so `idx_recipe_instructions` does not serve that predicate.

## Persistence

Changelog files under `src/main/resources/db/changelog/changes/` run in the order listed by `db.changelog-master.yaml`. Applied changesets stay as they were written. The next change is a new file included at the end of the master changelog.

`recipe_ingredient` is an `@ElementCollection` ordered by `ingredient_order`, with a cascade delete from `recipe`. Ingredient and instruction columns are `varchar(1000)` and not null. Servings and vegetarian are not null.

`recipe.version` is a non-null bigint. Hibernate assigns it through `@Version`. Update and delete load the row and write it in the same transaction, and the version column rejects a stale write with `OptimisticLockingFailureException`. The request body has no version field. Two requests that run one after the other both read the latest row, and the later commit wins. A 409 happens when another transaction commits the same row after this transaction has read it.

`created_date` and `last_modified_date` are `timestamp(6) with time zone`, not null. `@CreationTimestamp` sets `created_date` on insert and the column is not updatable. `@UpdateTimestamp` sets `last_modified_date` on insert and on update.

Sample recipes 1–5 come from `002-insert-sample-recipes.sql`, whose changeset context is `dev or test`. The dev profile sets the Liquibase context to `dev`. Tests set `test`. A base or prod startup leaves those rows out.

## Errors

Handled failures are RFC 9457 problem details (`application/problem+json`). `RecipeNotFoundException` is the client-safe exception: its message is the response detail. Every other application or framework message stays in the log. The client receives a fixed sentence.

Client errors are logged at warn as `{method} {path} -> {status} ({detail})`. Unexpected errors are logged at error with `errorId` and the stack trace. Add, update, and delete log at info when they start and when they finish, including the id once it exists.

| Condition | Status | Body |
| --- | --- | --- |
| Invalid field | 400 | Problem detail. `detail` lists each `field message` |
| Malformed or missing JSON | 400 | `Request body is missing or malformed` |
| Non-numeric id, such as `/api/recipes/abc` | 400 | `Invalid value for 'id'` |
| `IllegalArgumentException` | 400 | `Bad request` |
| Recipe does not exist | 404 | `Recipe not found with id: {id}` |
| `NoSuchElementException` | 404 | `Not found` |
| Stale update or delete, identifier present | 409 | `Recipe was modified concurrently with id: {id}` |
| Stale update or delete, identifier absent | 409 | `Recipe was modified concurrently` |
| Wrong HTTP method | 405 | Spring MVC's own response |
| Wrong `Content-Type` | 415 | Spring MVC's own response |
| Unexpected failure, including an unknown sort property | 500 | `Unexpected error. Quote reference {errorId} when reporting it.` The body also has an `errorId` property |

## Operations

Base actuator exposure is `health`, `info`, and `prometheus`. Health details stay off the response. Liveness and readiness probes are enabled. The dev profile adds `metrics`, `loggers`, and `mappings`, and shows health components. `env` and `heapdump` stay unmapped on every profile. Prod keeps the base exposure.

`info` includes the Gradle build info. Prometheus is the metrics scrape. OTLP metric export is disabled. HTTP server latency has a percentile histogram and SLOs from 50ms through 2s. Search is timed as `recipe.search` and appears as `recipe_search_seconds_count`. Metrics carry the tag `application=Recipes`.

Tracing is sampled at `0.1` in the base and prod profiles, and at `1.0` in dev. Log correlation uses the MDC keys `trace.id` and `span.id`. Prod writes console logs as ECS with `service.environment` `production`.

## Docker

`docker build` compiles the boot jar on Eclipse Temurin 26 JDK, extracts the Spring Boot layers, and copies them onto an Eclipse Temurin 26 JRE image. The process listens on port 8080 and runs as the non-root user `recipes`. Readiness is `GET /actuator/health/readiness`.

No Spring profile is set, so the container matches a base startup: in-memory H2 and actuator limited to `health`, `info`, and `prometheus`.

```bash
docker build -t recipes .
docker run --rm -p 8080:8080 recipes
```

`SPRING_PROFILES_ACTIVE=dev` turns on the dev profile. `prod` adds ECS console logs.

```bash
docker run --rm -p 8080:8080 -e SPRING_PROFILES_ACTIVE=dev recipes
```

The dev H2 console is at `/h2-console` with the JDBC URL `jdbc:h2:mem:recipes`, user `sa`, and an empty password. It sets `spring.h2.console.settings.web-allow-others`, because H2 otherwise serves the console to loopback callers only and a published port makes the browser arrive as the bridge gateway address. The console stays off in the base and prod profiles.

`compose.yaml` builds the same image and publishes port 8080. `SPRING_PROFILES_ACTIVE` passes through from the shell, and the container starts on the base configuration when the shell does not set it.

```bash
docker compose up --build
```

```bash
SPRING_PROFILES_ACTIVE=dev docker compose up --build
```

On PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
docker compose up --build
```

Stopping the container drops the in-memory database.

## Accepted behavior

These outcomes are the current contract. They follow from the decisions above or from the framework behavior this service leaves in place.

- A non-numeric `page` or `size` still returns 200. Spring Data catches `NumberFormatException` and substitutes 0. A size below 1 is then replaced by the default size of 20, so `page=abc` searches the first page.
- An unknown sort property returns 500 with an `errorId`. Spring Data throws `PropertyReferenceException`, and that type follows the unexpected-failure path. The property name stays in the log.
- The request body has no version field. A 409 surfaces only when two transactions overlap. A request that starts after the previous one has committed overwrites the row.
- Restarting the process drops every recipe, because H2 is in-memory. The next dev startup inserts the five sample recipes again. A base or prod startup comes up empty.
- Every caller who can reach the process can read and change every recipe.

## H2 Console (Dev profile)
http://localhost:8080/h2-console/
jdbc:h2:mem:recipes
username: sa
password:

## Swagger UI - OpenAPI
http://localhost:8080/swagger-ui/index.html

## Actuator
http://localhost:8080/actuator/info
http://localhost:8080/actuator/prometheus
http://localhost:8080/actuator/health/liveness
http://localhost:8080/actuator/health/readiness
http://localhost:8080/actuator/metrics/recipe.search (Endpoint needs to be called at least once before)