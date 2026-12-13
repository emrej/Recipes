package com.abn.recipes.repository;

import com.abn.recipes.domain.Recipe;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class RecipeRepositorySearchTest {

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void searchMatchesEachIngredientInsideTheCollection() {
        assertEquals(List.of(1L, 2L), idsOf(recipeRepository.searchRecipe(List.of("Garlic"), null, null, null, null)));
        assertEquals(List.of(3L), idsOf(recipeRepository.searchRecipe(List.of("tomato"), null, null, null, null)));
        assertEquals(List.of(1L), idsOf(recipeRepository.searchRecipe(List.of("garlic", "basil"), null, null, null, null)));
        assertEquals(List.of(), idsOf(recipeRepository.searchRecipe(List.of("garlic", "beef"), null, null, null, null)));
    }

    @Test
    void inclusiveIngredientMatchesTheWholeValueInsteadOfAPartOfIt() {
        assertEquals(List.of(1L), idsOf(recipeRepository.searchRecipe(List.of("cherry tomatoes"), null, null, null, null)));
        assertEquals(List.of(), idsOf(recipeRepository.searchRecipe(List.of("cherry"), null, null, null, null)));
        assertEquals(List.of(), idsOf(recipeRepository.searchRecipe(List.of("garl"), null, null, null, null)));
        assertEquals(List.of(), idsOf(recipeRepository.searchRecipe(List.of("olive"), null, null, null, null)));
    }

    @Test
    void exclusiveIngredientRemovesRecipesContainingIt() {
        assertEquals(List.of(3L, 4L, 5L), idsOf(recipeRepository.searchRecipe(null, List.of("garlic"), null, null, null)));
        assertEquals(List.of(1L, 2L, 3L), idsOf(recipeRepository.searchRecipe(null, List.of("onion"), null, null, null)));
    }

    @Test
    void exclusiveIngredientIsCaseInsensitiveAndMatchesTheWholeValue() {
        assertEquals(List.of(3L, 4L, 5L), idsOf(recipeRepository.searchRecipe(null, List.of("GARLIC"), null, null, null)));
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), idsOf(recipeRepository.searchRecipe(null, List.of("garl"), null, null, null)));
    }

    @Test
    void everyExclusiveIngredientIsExcluded() {
        assertEquals(List.of(3L, 5L), idsOf(recipeRepository.searchRecipe(null, List.of("garlic", "beef"), null, null, null)));
    }

    @Test
    void unknownExclusiveIngredientKeepsEveryRecipe() {
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), idsOf(recipeRepository.searchRecipe(null, List.of("saffron"), null, null, null)));
    }

    @Test
    void inclusiveAndExclusiveIngredientsAreCombined() {
        assertEquals(List.of(3L), idsOf(recipeRepository.searchRecipe(List.of("olive oil"), List.of("garlic"), null, null, null)));
        assertEquals(List.of(), idsOf(recipeRepository.searchRecipe(List.of("garlic"), List.of("garlic"), null, null, null)));
    }

    @Test
    void exclusiveIngredientsAreCombinedWithTheOtherFilters() {
        assertEquals(List.of(2L), idsOf(recipeRepository.searchRecipe(null, List.of("beef"), null, null, false)));
        assertEquals(List.of(5L), idsOf(recipeRepository.searchRecipe(null, List.of("garlic"), "stock", 3, true)));
    }

    @Test
    void blankExclusiveIngredientDoesNotFilter() {
        assertEquals(
                List.of(2L, 4L),
                idsOf(recipeRepository.searchRecipe(null, List.of("  "), null, null, false))
        );
    }

    @Test
    void searchIndexesAreCreated() {
        @SuppressWarnings("unchecked")
        List<String> indexNames = entityManager.createNativeQuery("""
                SELECT INDEX_NAME
                FROM INFORMATION_SCHEMA.INDEXES
                WHERE TABLE_SCHEMA = 'PUBLIC'
                  AND TABLE_NAME IN ('RECIPE', 'RECIPE_INGREDIENT')
                """).getResultList();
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
        assertEquals(
                List.of(2L, 4L),
                idsOf(recipeRepository.searchRecipe(List.of("  "), null, null, null, false))
        );
    }

    private List<Long> idsOf(List<Recipe> recipes) {
        return recipes.stream()
                .map(recipe -> (Long) entityManager.getEntityManagerFactory()
                        .getPersistenceUnitUtil()
                        .getIdentifier(recipe))
                .sorted()
                .toList();
    }
}
