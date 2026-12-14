---
name: recipes-api
description: >-
  Implements and changes the Recipes HTTP API: Spring MVC controllers, request
  and response DTOs, bean validation, ProblemDetail errors, and OpenAPI
  annotations. Use when adding or changing endpoints, JSON bodies, validation,
  status codes, or error handling, and when the user mentions API, endpoint,
  DTO, validation, controller, error handling, or OpenAPI.
---

# Recipes API

Package root is `com.abn.recipes`. The HTTP API is Spring MVC (`spring-boot-starter-webmvc`). Keep controllers thin and map every response through a DTO. `spring-boot-starter-aspectj` stays on the classpath because `@Timed` is a Spring AOP aspect. Add `spring-boot-starter-restclient` only when the application calls another service.

## Layers

| Piece | Package | Role |
| --- | --- | --- |
| Controller | `controller` | HTTP, `@Valid`, status, OpenAPI |
| Service | `service` | Transactions, logging, `RecipeResponse.from` |
| Request DTO | `dto` | `record` input and bean validation |
| Response DTO | `dto` | `record` with `from(Recipe)` |

- Constructor injection. No field injection and no `@Autowired` on constructors.
- Controller constructor is package-private. Service constructor is public.
- Never return `Recipe` from a controller or service method. Map with `RecipeResponse.from`.
- Request and response DTOs are records. Do not add Lombok to types in `dto`. Read components with their accessors (`ingredients()`), not JavaBeans getters.
- Spring Boot 4.2 binds `@RequestBody` JSON with Jackson 3 through the canonical constructor. Put constraints on the record components. Use wrapper types (`Long`, `Integer`, `Boolean`) for values the client may omit. A missing property is null. `@Size`, `@Pattern`, and `@Positive` accept null unless `@NotNull` or `@NotBlank` is also present, which is what partial PATCH and optional search filters depend on.
- Records stay immutable. `RecipeUpdateRequest.mergeForPatch` writes present components onto the entity and leaves null components unchanged.
- `RecipeResponse.from` copies `ingredients` with `List.copyOf`. The response must not keep the persistent collection. It also copies `createdDate` and `lastModifiedDate`. Those fields are absent from add and update requests.

## Endpoints

Base path `/api/recipes`. Declare `consumes` and `produces` as `application/json` on methods that have a body or a JSON response. Map the collection with `@PostMapping` and `@PatchMapping` and no extra path. A trailing slash is a different path.

| Action | Mapping | Status | Body |
| --- | --- | --- | --- |
| Get | `GET /{id}` | 200 | `RecipeResponse` |
| Search | `GET /search` | 200 | `PagedModel<RecipeResponse>` |
| Add | `POST` on `/api/recipes` | 201 | `RecipeResponse` and `Location` ending in `/api/recipes/{id}` |
| Update | `PATCH` on `/api/recipes` | 200 | `RecipeResponse` |
| Delete | `DELETE /{id}` | 204 | empty `ResponseEntity<Void>` |

Search takes `RecipeSearchRequest` from query parameters, plus `page`, `size`, and `sort`. Repeat `inclusiveIngredients` and `exclusiveIngredients` once per value. Default pageable is `@PageableDefault(size = 20, sort = "id")`. Max page size is 100 in `application.yaml`. Return `new PagedModel<>(servicePage)`.

Update is a partial patch. `RecipeUpdateRequest` carries the id. Null fields stay unchanged. Apply them only through `mergeForPatch`.

Class-level `@Tag`, method-level `@Operation(summary, description)`, and class-level `@Validated`. Put `@Valid` on request bodies that declare constraints. Put `@Schema(description = "...")` on every request and response record component. Describe path `id` and the search `page`, `size`, and `sort` query parameters with `@Parameter`.

## Validation messages

`GlobalExceptionHandler` prefixes each field name, then joins failures sorted. Message text is the remainder only.

```java
@NotBlank(message = "must not be blank")
@Size(min = 3, max = 1000, message = "must be between 3 and 1000 characters")
```

Resulting detail looks like `instructions must not be blank`. Do not repeat the field name inside the message.

Current limits, keep them aligned with the columns:

- Ingredient: not blank, at least 3 characters. The list holds at most 30 items. Add requires a non-empty list. Patch uses `@Size(min = 1)` so a present list cannot be empty, and a null list means "leave unchanged". `@Size(max = 30)` applies to both.
- Instructions: 3–1000 characters. Patch also rejects blank text when the field is present.
- `numberOfServings`: positive integer. Required on add, optional on patch.
- `vegetarian`: required on add, optional on patch.

## Errors

Handle failures in `GlobalExceptionHandler` as `ProblemDetail`.

- `RecipeNotFoundException`: 404, its message is client-safe (`Recipe not found with id: {id}`). Throw it from the service when `findById` is empty. Log with `logClientError`.
- `OptimisticLockingFailureException`: 409, detail `Recipe was modified concurrently with id: {id}` when the identifier is present. Do not return the exception message. Log the cause. `@Version` on `Recipe` produces this when update or delete writes a stale row.
- Bean validation and `ConstraintViolationException`: 400, sorted `field message` details.
- Malformed JSON: 400, detail `Request body is missing or malformed`.
- `IllegalArgumentException` and any other unexpected exception: fixed client text only. Log the real cause. Unexpected errors add a UUID `errorId` property and the same id in the detail (`Unexpected error. Quote reference {errorId} when reporting it.`).
- If the exception implements `ErrorResponse`, rethrow it so Spring keeps its own status.

## Service

- `@Transactional(readOnly = true)` on reads. `@Transactional` on add, update, and delete.
- Update and delete load with `findById`. Do not lock the row. `@Version` rejects the write when another transaction committed that row after it was read.
- Log `info` at the start and finish of add, update, and delete, including the id when it exists.
- `@Timed(value = "recipe.search", description = "Recipe search duration")` stays on search. Name new timers `recipe.<action>`.
- Build new recipes with `Recipe.builder()`. Do not set the id, `version`, `createdDate`, or `lastModifiedDate`.
- Add and update call `saveAndFlush` before `RecipeResponse.from`. The timestamps are assigned at flush.

## Checklist

- [ ] Controller method delegates to `RecipeService` and returns a DTO, 201 with `Location`, or 204
- [ ] `@Operation` present
- [ ] `@Schema` descriptions present on request and response components
- [ ] Validation messages omit the field name
- [ ] Not-found uses `RecipeNotFoundException`
- [ ] Client response does not include exception messages from `IllegalArgumentException` or unexpected failures
- [ ] `WebMvcTest` covers the new or changed contract (`recipes-tests`)
