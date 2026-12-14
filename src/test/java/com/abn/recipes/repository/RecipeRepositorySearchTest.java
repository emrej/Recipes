package com.abn.recipes.repository;

import com.abn.recipes.domain.Recipe;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class RecipeRepositorySearchTest {

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void searchMatchesEachIngredientInsideTheCollection() {
        assertEquals(List.of(1L, 2L), searchIds(List.of("Garlic"), null, null, null, null));
        assertEquals(List.of(3L), searchIds(List.of("tomato"), null, null, null, null));
        assertEquals(List.of(1L), searchIds(List.of("garlic", "basil"), null, null, null, null));
        assertEquals(List.of(), searchIds(List.of("garlic", "beef"), null, null, null, null));
    }

    @Test
    void inclusiveIngredientMatchesTheWholeValueInsteadOfAPartOfIt() {
        assertEquals(List.of(1L), searchIds(List.of("cherry tomatoes"), null, null, null, null));
        assertEquals(List.of(), searchIds(List.of("cherry"), null, null, null, null));
        assertEquals(List.of(), searchIds(List.of("garl"), null, null, null, null));
        assertEquals(List.of(), searchIds(List.of("olive"), null, null, null, null));
    }

    @Test
    void exclusiveIngredientRemovesRecipesContainingIt() {
        assertEquals(List.of(3L, 4L, 5L), searchIds(null, List.of("garlic"), null, null, null));
        assertEquals(List.of(1L, 2L, 3L), searchIds(null, List.of("onion"), null, null, null));
    }

    @Test
    void exclusiveIngredientIsCaseInsensitiveAndMatchesTheWholeValue() {
        assertEquals(List.of(3L, 4L, 5L), searchIds(null, List.of("GARLIC"), null, null, null));
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), searchIds(null, List.of("garl"), null, null, null));
    }

    @Test
    void everyExclusiveIngredientIsExcluded() {
        assertEquals(List.of(3L, 5L), searchIds(null, List.of("garlic", "beef"), null, null, null));
    }

    @Test
    void unknownExclusiveIngredientKeepsEveryRecipe() {
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), searchIds(null, List.of("saffron"), null, null, null));
    }

    @Test
    void inclusiveAndExclusiveIngredientsAreCombined() {
        assertEquals(List.of(3L), searchIds(List.of("olive oil"), List.of("garlic"), null, null, null));
        assertEquals(List.of(), searchIds(List.of("garlic"), List.of("garlic"), null, null, null));
    }

    @Test
    void exclusiveIngredientsAreCombinedWithTheOtherFilters() {
        assertEquals(List.of(2L), searchIds(null, List.of("beef"), null, null, false));
        assertEquals(List.of(5L), searchIds(null, List.of("garlic"), "stock", 3, true));
    }

    @Test
    void blankExclusiveIngredientDoesNotFilter() {
        assertEquals(List.of(2L, 4L), searchIds(null, List.of("  "), null, null, false));
    }

    @Test
    @Transactional
    void searchWildcardCharacterAsPlainText() {
        Recipe recipe = recipeRepository.save(Recipe.builder()
                .ingredients(List.of("sugar"))
                .instructions("Reduce the sauce by 50% and serve")
                .numberOfServings(2)
                .vegetarian(true)
                .build());

        assertEquals(List.of(recipe.getId()), searchIds(null, null, "50%", null, null));
        assertEquals(List.of(), searchIds(null, null, "by%serve", null, null));
    }

    @Test
    void searchReturnsRequestedPageAndReportsTheTotalCount() {
        Page<Recipe> firstPage = searchPage(PageRequest.of(0, 2, Sort.by("id")));

        assertEquals(List.of(1L, 2L), idsOf(firstPage.getContent()));
        assertEquals(5, firstPage.getTotalElements());
        assertEquals(3, firstPage.getTotalPages());
        assertTrue(firstPage.hasNext());
    }

    @Test
    void searchReturnsTheLastPageWithTheRemainingRecipes() {
        Page<Recipe> lastPage = searchPage(PageRequest.of(2, 2, Sort.by("id")));

        assertEquals(List.of(5L), idsOf(lastPage.getContent()));
        assertEquals(5, lastPage.getTotalElements());
        assertTrue(lastPage.isLast());
    }

    @Test
    void countQueryIsBuiltFromTheIngredientFiltersAsWell() {
        Page<Recipe> page = recipeRepository.searchRecipe(
                List.of("garlic"),
                List.of("beef"),
                null,
                null,
                null,
                PageRequest.of(0, 1, Sort.by("id"))
        );

        assertEquals(List.of(1L), idsOf(page.getContent()));
        assertEquals(2, page.getTotalElements());
    }

    @Test
    void searchIndexesAreCreated() {
        List<String> indexNames = jdbcTemplate.queryForList("""
                SELECT INDEX_NAME
                FROM INFORMATION_SCHEMA.INDEXES
                WHERE TABLE_SCHEMA = 'PUBLIC'
                  AND TABLE_NAME IN ('RECIPE', 'RECIPE_INGREDIENT')
                """, String.class);
        List<String> normalizedNames = indexNames.stream()
                .map(name -> name.toLowerCase(Locale.ROOT))
                .toList();
        assertTrue(normalizedNames.containsAll(List.of(
                "idx_recipe_vegetarian",
                "idx_recipe_number_of_servings",
                "idx_recipe_instructions",
                "idx_recipe_ingredient_ingredient"
        )));
    }

    @Test
    void blankIngredientListDoesNotFilter() {
        assertEquals(List.of(2L, 4L), searchIds(List.of("  "), null, null, null, false));
    }

    @Test
    void nullIngredientEntryDoesNotFilter() {
        assertEquals(List.of(1L, 2L), searchIds(Arrays.asList("garlic", null), null, null, null, null));
        assertEquals(List.of(3L, 4L, 5L), searchIds(null, Arrays.asList(null, "garlic"), null, null, null));
    }

    @Test
    void blankInstructionTextDoesNotFilter() {
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), searchIds(null, null, "   ", null, null));
    }

    @Test
    @Transactional
    void searchTreatsUnderscoreAndBackslashAsPlainText() {
        Recipe recipe = recipeRepository.save(Recipe.builder()
                .ingredients(List.of("flour"))
                .instructions("pre_heat the oven for 10 minutes, then add 1\\2 teaspoon of salt")
                .numberOfServings(2)
                .vegetarian(true)
                .build());

        assertEquals(List.of(recipe.getId()), searchIds(null, null, "pre_heat", null, null));
        assertEquals(List.of(), searchIds(null, null, "10_minutes", null, null));
        assertEquals(List.of(recipe.getId()), searchIds(null, null, "1\\2", null, null));
    }

    private List<Long> searchIds(List<String> inclusiveIngredients,
                                 List<String> exclusiveIngredients,
                                 String instructions,
                                 Integer numberOfServings,
                                 Boolean vegetarian) {
        Page<Recipe> recipes = recipeRepository.searchRecipe(
                inclusiveIngredients,
                exclusiveIngredients,
                instructions,
                numberOfServings,
                vegetarian,
                Pageable.unpaged()
        );
        return idsOf(recipes.getContent());
    }

    private Page<Recipe> searchPage(Pageable pageable) {
        return recipeRepository.searchRecipe(null, null, null, null, null, pageable);
    }

    private List<Long> idsOf(List<Recipe> recipes) {
        return recipes.stream()
                .map(Recipe::getId)
                .sorted()
                .toList();
    }
}
