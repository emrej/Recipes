package com.abn.recipes.service;

import com.abn.recipes.dto.RecipeResponse;
import com.abn.recipes.dto.RecipeSearchRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class RecipeServiceSearchTest {

    @Autowired
    private RecipeService recipeService;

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
