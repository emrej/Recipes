package com.abn.recipes.service;

import com.abn.recipes.dto.RecipeAddRequest;
import com.abn.recipes.dto.RecipeResponse;
import com.abn.recipes.dto.RecipeUpdateRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RecipeServiceTimestampTest {

    @Autowired
    private RecipeService recipeService;

    @Test
    void updateKeepsCreatedDateAndMovesLastModifiedDate() throws Exception {
        RecipeResponse created = recipeService.addRecipe(new RecipeAddRequest(
                List.of("salt"),
                "Boil the potatoes",
                2,
                true
        ));

        assertNotNull(created.createdDate());
        assertFalse(created.lastModifiedDate().isBefore(created.createdDate()));

        Thread.sleep(5);

        RecipeResponse updated = recipeService.updateRecipe(new RecipeUpdateRequest(
                created.id(),
                null,
                "Fry the potatoes",
                null,
                null
        ));

        assertEquals(created.createdDate(), updated.createdDate());
        assertTrue(updated.lastModifiedDate().isAfter(created.lastModifiedDate()));
        assertEquals(List.of("salt"), updated.ingredients());
        assertEquals(2, updated.numberOfServings());

        RecipeResponse stored = recipeService.getRecipe(created.id());
        assertEquals(updated.createdDate(), stored.createdDate());
        assertEquals(updated.lastModifiedDate(), stored.lastModifiedDate());
    }
}
