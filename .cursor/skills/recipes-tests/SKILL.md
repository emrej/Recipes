---
name: recipes-tests
description: >-
  Writes and runs Recipes tests on Spring Boot 4, JUnit 5, MockMvc, and the
  Liquibase H2 fixture. Use when adding or changing tests, fixing failures,
  or when the user mentions test, JUnit, MockMvc, or WebMvcTest.
---

# Recipes tests

JUnit 5 (`useJUnitPlatform`). Test classes are package-private. Test method names state the behavior in camel case (`searchKeepsInclusiveAndExclusiveIngredientsApart`). Assertions use JUnit `assertEquals` / `assertTrue` and MockMvc `jsonPath`. No new test framework.

Run from the repository root:

```bash
gradlew.bat test
gradlew.bat test --tests com.abn.recipes.controller.RecipeControllerValidationTest
```

On a Unix shell the wrapper is `./gradlew`.

## Which slice

| Change | Test | Annotations |
| --- | --- | --- |
| HTTP contract, validation, status, JSON shape | `controller` or `exception` | `@WebMvcTest(RecipeController.class)`, `@MockitoBean RecipeService` |
| Search or service behavior against stored recipes | `service` | `@SpringBootTest`, real `RecipeService` |
| Query semantics or SQL shape | `repository` | `@SpringBootTest`, real `RecipeRepository` |
| Actuator exposure or Prometheus metrics | `ActuatorEndpointsTest` | `@SpringBootTest`, `@AutoConfigureMockMvc`, `@AutoConfigureMetrics` |

Boot 4 test imports used in this repo:

- `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest`
- `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`
- `org.springframework.test.context.bean.override.mockito.MockitoBean`
- `org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics`

Controller tests build JSON with text blocks. Create and update the collection at `/api/recipes`, with no trailing slash. A successful add expects `201` and a `Location` header ending in `/api/recipes/{id}`. When validation should fail, `verify(recipeService, never())` the service call. Expect `application/problem+json` for handled errors.

`src/test/resources/config/application.yaml` sets `spring.liquibase.contexts` to `test` so the H2 sample changeset runs. Keep test-only overrides in `classpath:/config/`, not in `src/test/resources/application.yaml`. A test file of that name hides `src/main/resources/application.yaml`.

Service and repository tests use the Liquibase sample rows (ids 1–5 in `002-insert-sample-recipes.sql`). Read that file before asserting ids or ingredient lists. Mark tests that insert extra rows with `@Transactional` so they roll back.

`RecipeRepositoryQueryCountTest` enables Hibernate statistics and asserts a single prepared statement for search and `findById`. Extend it when a new read loads `ingredients`.

## Error tests

Add handler coverage in `GlobalExceptionHandlerTest`:

- Problem status and `application/problem+json`
- Client body contains the safe detail only
- Log line contains the method, path, status, and the real cause
- Unexpected failures include `errorId` and omit the exception message from the body

## Checklist

- [ ] Slice matches the layer that changed
- [ ] Boot 4 imports above
- [ ] Validation failures do not call the service
- [ ] Fixture-dependent ids still match `002-insert-sample-recipes.sql`
- [ ] `gradlew.bat test` passes
