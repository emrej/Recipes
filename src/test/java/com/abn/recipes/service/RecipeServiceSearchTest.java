package com.abn.recipes.service;

import com.abn.recipes.dto.RecipeResponse;
import com.abn.recipes.dto.RecipeSearchRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class RecipeServiceSearchTest {

    @Autowired
    private RecipeService recipeService;

    @Test
    void searchKeepsInclusiveAndExclusiveIngredientsApart() {
        RecipeSearchRequest request = new RecipeSearchRequest();
        request.setInclusiveIngredients(List.of("olive oil"));
        request.setExclusiveIngredients(List.of("garlic"));

        assertEquals(List.of(3L), idsOf(request));
    }

    @Test
    void searchWithoutFiltersReturnsEveryRecipe() {
        assertEquals(List.of(1L, 2L, 3L, 4L, 5L), idsOf(new RecipeSearchRequest()));
    }

    private List<Long> idsOf(RecipeSearchRequest request) {
        return recipeService.searchRecipes(request).stream()
                .map(RecipeResponse::id)
                .sorted()
                .toList();
    }
}
