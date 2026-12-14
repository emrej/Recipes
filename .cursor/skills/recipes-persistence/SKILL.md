---
name: recipes-persistence
description: >-
  Changes Recipes persistence: JPA entities, Spring Data repositories,
  Criteria specifications, and Liquibase changelogs. Use when changing the
  schema, entities, queries, search filters, indexes, or sample data, and
  when the user mentions JPA, Liquibase, migration, database, entity,
  repository, specification, or search.
---

# Recipes persistence

Schema changes go through Liquibase. The changelog path is `spring.liquibase.change-log`. `spring.jpa.hibernate.ddl-auto` is `validate`. `spring.jpa.open-in-view` is `false`: load associations inside the transaction, then map the DTO. The database is in-memory H2. Hibernate fails startup when the entity and the changelog disagree.

## Entity

Follow `Recipe`:

- `@Getter` `@Setter` `@Builder`
- `@NoArgsConstructor(access = AccessLevel.PROTECTED)` and `@AllArgsConstructor(access = AccessLevel.PRIVATE)`
- Private fields
- `@GeneratedValue(strategy = GenerationType.IDENTITY)` for ids
- Query with the generated metamodel (`Recipe_`), not string attribute names. The `hibernate-jpamodelgen` annotation processor already runs.

`ingredients` is an `@ElementCollection` on `recipe_ingredient` (`recipe_id`, `ingredient_order`, `ingredient`), ordered by `@OrderColumn`. Ingredient and instructions columns are `varchar(1000)` and not null. Servings and vegetarian are not null.

`@Version Long version` maps to `recipe.version` (`bigint`, not null). Hibernate owns the value. Do not set it in `Recipe.builder()`. A stale update or delete fails with `OptimisticLockingFailureException`.

`createdDate` and `lastModifiedDate` are `Instant` columns `created_date` and `last_modified_date` (`timestamp(6) with time zone`, not null). `@CreationTimestamp` sets `createdDate` on insert and it is not updatable. `@UpdateTimestamp` sets `lastModifiedDate` on insert and update. Do not set either in `Recipe.builder()` or accept them from the client.

Indexes on the entity and in Liquibase use the same names:

- `idx_recipe_vegetarian`
- `idx_recipe_number_of_servings`
- `idx_recipe_instructions`
- `idx_recipe_ingredient_ingredient`

## Repository

`RecipeRepository` extends `JpaRepository<Recipe, Long>` and `JpaSpecificationExecutor<Recipe>`.

Any method that returns a recipe and then reads `ingredients` needs `@EntityGraph(attributePaths = {"ingredients"})`. `findById` and `findAll(Specification, Pageable)` already have it. A missing graph shows up as more than one prepared statement in `RecipeRepositoryQueryCountTest`.

Put new criteria in `RecipeSpecifications` (final class, private constructor, static factories). Compose with `Specification.allOf`. Skip null and blank filters so an empty search returns every recipe.

## Search semantics

`RecipeRepository.searchRecipe` delegates to `RecipeSpecifications.search`. Preserve this behavior:

- Inclusive ingredients: every listed value must match one stored ingredient. Match is case-insensitive and exact (`garlic` does not match `garam masala` or `garl`). Combine with `exists` subqueries so a recipe must contain all of them.
- Exclusive ingredients: `not` of the same match. A recipe is removed when it contains any listed value.
- Blank or null ingredient entries are ignored.
- Instructions: case-insensitive contains. Escape `\`, `%`, and `_` with `\` before wrapping in `%...%`, and pass that escape character to `like`.
- `numberOfServings`: `>=` the requested value. Ignore null and values below 1.
- `vegetarian`: equality when non-null.

## Liquibase

Master file: `src/main/resources/db/changelog/db.changelog-master.yaml`. It includes numbered files under `changes/` in order.

New change:

1. Add `changes/NNN-short-name.yaml` (or `.sql` with `-- liquibase formatted sql` when a formatted SQL change is clearer).
2. `id` matches the filename without the extension. `author: recipes`.
3. Include it at the end of the master changelog.
4. Never edit a changeset that has already been applied, including its `-- changeset` line. Add the next number. In a formatted SQL file, `-- liquibase formatted sql` and `-- changeset` are Liquibase directives. The database ignores them as comments. Deleting either line drops the changeset metadata, so later changes can run twice or the context filter can disappear.
5. Update the entity, including `@Index` and column lengths, in the same change.
6. `002-insert-sample-recipes.sql` is the H2 fixture for repository and service tests (recipe ids 1–5, identity restart at 6). Its changeset context is `"dev or test"`, quoted so Liquibase keeps the whole expression. The dev profile sets `spring.liquibase.contexts` to `dev`. Tests set `test` in `src/test/resources/config/application.yaml`. The base profile does not load these rows. Change the fixture only together with `RecipeRepositorySearchTest` and `RecipeServiceSearchTest`.

## Checklist

- [ ] Changelog and entity describe the same tables, nullability, lengths, and index names
- [ ] `spring.jpa.open-in-view` stays `false` and `spring.liquibase.change-log` stays under `spring.liquibase`
- [ ] New recipe reads use `@EntityGraph` for `ingredients`
- [ ] Specifications use `Recipe_` and keep the search semantics above
- [ ] Query-count test still expects one prepared statement for search and `findById`
