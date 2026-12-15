package com.abn.recipes.service;

import com.abn.recipes.dto.RecipeAddRequest;
import com.abn.recipes.dto.RecipeResponse;
import com.abn.recipes.dto.RecipeSearchRequest;
import com.abn.recipes.dto.RecipeUpdateRequest;
import com.abn.recipes.exception.RecipeNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class RecipeServiceTest {

    private static final String SPAGHETTI_INSTRUCTIONS =
            "Cook the spaghetti until al dente. Saute garlic in olive oil, add cherry tomatoes and basil, then toss with the pasta.";

    private static final List<String> SPAGHETTI_INGREDIENTS = List.of(
            "spaghetti", "cherry tomatoes", "garlic", "basil", "olive oil"
    );

    @Autowired
    private RecipeService recipeService;

    @Test
    void getRecipeReturnsStoredRecipeWithIngredientsInOrder() {
        RecipeResponse recipe = recipeService.getRecipe(1L);

        assertEquals(1L, recipe.id());
        assertEquals(SPAGHETTI_INGREDIENTS, recipe.ingredients());
        assertEquals(SPAGHETTI_INSTRUCTIONS, recipe.instructions());
        assertEquals(4, recipe.numberOfServings());
        assertEquals(true, recipe.vegetarian());
        assertNotNull(recipe.createdDate());
        assertNotNull(recipe.lastModifiedDate());
        assertThrows(UnsupportedOperationException.class, () -> recipe.ingredients().add("salt"));
    }

    @Test
    void getRecipeThrowsWhenRecipeDoesNotExist() {
        RecipeNotFoundException failure = assertThrows(
                RecipeNotFoundException.class,
                () -> recipeService.getRecipe(99999L)
        );

        assertEquals("Recipe not found with id: 99999", failure.getMessage());
    }

    @Test
    @Transactional
    void addRecipeStoresRecipeAndReturnsSavedValues() {
        RecipeResponse created = recipeService.addRecipe(new RecipeAddRequest(
                List.of("potatoes", "butter", "chives"),
                "Boil the potatoes until tender, then toss with butter and chives.",
                4,
                true
        ));

        assertNotNull(created.id());
        assertEquals(List.of("potatoes", "butter", "chives"), created.ingredients());
        assertEquals("Boil the potatoes until tender, then toss with butter and chives.", created.instructions());
        assertEquals(4, created.numberOfServings());
        assertEquals(true, created.vegetarian());
        assertNotNull(created.createdDate());
        assertNotNull(created.lastModifiedDate());
        assertFalse(created.lastModifiedDate().isBefore(created.createdDate()));

        RecipeResponse stored = recipeService.getRecipe(created.id());
        assertEquals(created, stored);
    }

    @Test
    @Transactional
    void updateRecipePatchesOnlyProvidedFields() {
        RecipeResponse before = recipeService.getRecipe(1L);

        RecipeResponse updated = recipeService.updateRecipe(new RecipeUpdateRequest(
                1L,
                null,
                "Toss the pasta with garlic and basil",
                null,
                false
        ));

        assertEquals(1L, updated.id());
        assertEquals(SPAGHETTI_INGREDIENTS, updated.ingredients());
        assertEquals("Toss the pasta with garlic and basil", updated.instructions());
        assertEquals(4, updated.numberOfServings());
        assertEquals(false, updated.vegetarian());
        assertEquals(before.createdDate(), updated.createdDate());
        assertTrue(updated.lastModifiedDate().isAfter(before.lastModifiedDate()));

        RecipeResponse stored = recipeService.getRecipe(1L);
        assertEquals(updated, stored);
    }

    @Test
    @Transactional
    void updateRecipeReplacesAllProvidedFieldsIncludingIngredientOrder() {
        RecipeResponse updated = recipeService.updateRecipe(new RecipeUpdateRequest(
                1L,
                List.of("zucchini", "almonds", "lemon"),
                "Roast the zucchini and finish with toasted almonds and lemon.",
                2,
                false
        ));

        assertEquals(1L, updated.id());
        assertEquals(List.of("zucchini", "almonds", "lemon"), updated.ingredients());
        assertEquals("Roast the zucchini and finish with toasted almonds and lemon.", updated.instructions());
        assertEquals(2, updated.numberOfServings());
        assertEquals(false, updated.vegetarian());

        RecipeResponse stored = recipeService.getRecipe(1L);
        assertEquals(updated, stored);
    }

    @Test
    @Transactional
    void updateRecipeLeavesStoredFieldsUnchangedWhenPatchHasNoChanges() {
        RecipeResponse before = recipeService.getRecipe(1L);

        RecipeResponse updated = recipeService.updateRecipe(new RecipeUpdateRequest(
                1L,
                null,
                null,
                null,
                null
        ));

        assertEquals(before.id(), updated.id());
        assertEquals(before.ingredients(), updated.ingredients());
        assertEquals(before.instructions(), updated.instructions());
        assertEquals(before.numberOfServings(), updated.numberOfServings());
        assertEquals(before.vegetarian(), updated.vegetarian());
        assertEquals(before.createdDate(), updated.createdDate());
    }

    @Test
    void updateRecipeThrowsWhenRecipeDoesNotExist() {
        RecipeNotFoundException failure = assertThrows(
                RecipeNotFoundException.class,
                () -> recipeService.updateRecipe(new RecipeUpdateRequest(
                        99999L,
                        null,
                        "Toss the pasta with garlic and basil",
                        null,
                        null
                ))
        );

        assertEquals("Recipe not found with id: 99999", failure.getMessage());
    }

    @Test
    @Transactional
    void deleteRecipeRemovesStoredRecipe() {
        recipeService.deleteRecipe(1L);

        RecipeNotFoundException failure = assertThrows(
                RecipeNotFoundException.class,
                () -> recipeService.getRecipe(1L)
        );

        assertEquals("Recipe not found with id: 1", failure.getMessage());
    }

    @Test
    void deleteRecipeThrowsWhenRecipeDoesNotExist() {
        RecipeNotFoundException failure = assertThrows(
                RecipeNotFoundException.class,
                () -> recipeService.deleteRecipe(99999L)
        );

        assertEquals("Recipe not found with id: 99999", failure.getMessage());
    }

    @Test
    void searchKeepsInclusiveAndExclusiveIngredientsApart() {
        RecipeSearchRequest request = new RecipeSearchRequest(
                List.of("olive oil"),
                List.of("garlic"),
                null,
                null,
                null
        );

        assertEquals(List.of(3L), idsOf(request));
    }

    @Test
    void searchWithoutFiltersReturnsEveryRecipe() {
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), idsOf(new RecipeSearchRequest(null, null, null, null, null)));
    }

    @Test
    void searchMapsThePageContentWithoutLosingTheMetadata() {
        Page<RecipeResponse> secondPage = recipeService.searchRecipes(
                new RecipeSearchRequest(null, null, null, null, null),
                PageRequest.of(1, 2, Sort.by("id"))
        );

        assertEquals(List.of(3L, 4L), secondPage.getContent().stream().map(RecipeResponse::id).toList());
        assertEquals(5, secondPage.getTotalElements());
        assertEquals(1, secondPage.getNumber());
        assertEquals(2, secondPage.getSize());
    }

    private List<Long> idsOf(RecipeSearchRequest request) {
        return recipeService.searchRecipes(request, Pageable.unpaged()).stream()
                .map(RecipeResponse::id)
                .sorted()
                .toList();
    }
}
