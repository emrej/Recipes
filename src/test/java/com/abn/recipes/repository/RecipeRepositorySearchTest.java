package com.abn.recipes.repository;

import com.abn.recipes.controller.domain.Recipe;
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
        assertEquals(List.of(1L, 2L), idsOf(recipeRepository.searchRecipe(List.of("Garlic"), null, null, null)));
        assertEquals(List.of(1L, 3L), idsOf(recipeRepository.searchRecipe(List.of("tomato"), null, null, null)));
        assertEquals(List.of(1L), idsOf(recipeRepository.searchRecipe(List.of("garlic", "basil"), null, null, null)));
        assertEquals(List.of(), idsOf(recipeRepository.searchRecipe(List.of("garlic", "beef"), null, null, null)));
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
                idsOf(recipeRepository.searchRecipe(List.of("  "), null, null, false))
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
