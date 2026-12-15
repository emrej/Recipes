package com.abn.recipes.service;

import com.abn.recipes.domain.Recipe;
import com.abn.recipes.dto.RecipeAddRequest;
import com.abn.recipes.dto.RecipeResponse;
import com.abn.recipes.dto.RecipeSearchRequest;
import com.abn.recipes.dto.RecipeUpdateRequest;
import com.abn.recipes.exception.RecipeNotFoundException;
import com.abn.recipes.repository.RecipeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecipeServiceUnitTest {

    private static final Instant CREATED = Instant.parse("2024-05-01T10:15:30Z");
    private static final Instant MODIFIED = Instant.parse("2024-06-01T08:00:00Z");

    @Mock
    private RecipeRepository recipeRepository;

    @InjectMocks
    private RecipeService recipeService;

    @Test
    void getRecipeMapsFoundEntityToResponseWithDetachedIngredients() {
        List<String> mutableIngredients = new ArrayList<>(List.of("garlic", "basil"));
        Recipe stored = recipe(1L, mutableIngredients, "Cook pasta", 4, true);
        when(recipeRepository.findById(1L)).thenReturn(Optional.of(stored));

        RecipeResponse response = recipeService.getRecipe(1L);
        mutableIngredients.add("salt");

        assertEquals(1L, response.id());
        assertEquals(List.of("garlic", "basil"), response.ingredients());
        assertEquals("Cook pasta", response.instructions());
        assertEquals(4, response.numberOfServings());
        assertEquals(true, response.vegetarian());
        assertEquals(CREATED, response.createdDate());
        assertEquals(MODIFIED, response.lastModifiedDate());
        assertThrows(UnsupportedOperationException.class, () -> response.ingredients().add("pepper"));
        verify(recipeRepository).findById(1L);
    }

    @Test
    void getRecipeThrowsWhenRepositoryReturnsEmpty() {
        when(recipeRepository.findById(99L)).thenReturn(Optional.empty());

        RecipeNotFoundException failure = assertThrows(
                RecipeNotFoundException.class,
                () -> recipeService.getRecipe(99L)
        );

        assertEquals("Recipe not found with id: 99", failure.getMessage());
        verify(recipeRepository).findById(99L);
    }

    @Test
    void searchRecipesDelegatesFiltersAndMapsPage() {
        RecipeSearchRequest request = new RecipeSearchRequest(
                List.of("olive oil"),
                List.of("garlic"),
                "dress",
                2,
                true
        );
        Pageable pageable = PageRequest.of(1, 2, Sort.by("id"));
        Recipe found = recipe(3L, List.of("tomato", "olive oil"), "Dress with olive oil", 2, true);
        when(recipeRepository.searchRecipe(
                List.of("olive oil"),
                List.of("garlic"),
                "dress",
                2,
                true,
                pageable
        )).thenReturn(new PageImpl<>(List.of(found), pageable, 5));

        Page<RecipeResponse> page = recipeService.searchRecipes(request, pageable);

        assertEquals(1, page.getContent().size());
        assertEquals(3L, page.getContent().getFirst().id());
        assertEquals(List.of("tomato", "olive oil"), page.getContent().getFirst().ingredients());
        assertEquals(5, page.getTotalElements());
        assertEquals(1, page.getNumber());
        assertEquals(2, page.getSize());
        verify(recipeRepository).searchRecipe(
                List.of("olive oil"),
                List.of("garlic"),
                "dress",
                2,
                true,
                pageable
        );
    }

    @Test
    void addRecipeBuildsEntityFlushesAndReturnsMappedResponse() {
        RecipeAddRequest request = new RecipeAddRequest(
                List.of("potatoes", "butter"),
                "Boil the potatoes",
                4,
                true
        );
        Recipe saved = recipe(10L, List.of("potatoes", "butter"), "Boil the potatoes", 4, true);
        when(recipeRepository.saveAndFlush(any(Recipe.class))).thenReturn(saved);

        RecipeResponse response = recipeService.addRecipe(request);

        ArgumentCaptor<Recipe> captor = ArgumentCaptor.forClass(Recipe.class);
        verify(recipeRepository).saveAndFlush(captor.capture());
        Recipe passed = captor.getValue();
        assertNull(passed.getId());
        assertEquals(List.of("potatoes", "butter"), passed.getIngredients());
        assertEquals("Boil the potatoes", passed.getInstructions());
        assertEquals(4, passed.getNumberOfServings());
        assertEquals(true, passed.getVegetarian());

        assertEquals(10L, response.id());
        assertEquals(List.of("potatoes", "butter"), response.ingredients());
        assertEquals("Boil the potatoes", response.instructions());
        assertEquals(4, response.numberOfServings());
        assertEquals(true, response.vegetarian());
        assertEquals(CREATED, response.createdDate());
        assertEquals(MODIFIED, response.lastModifiedDate());
    }

    @Test
    void updateRecipePatchesOnlyProvidedFieldsAndFlushes() {
        Recipe existing = recipe(1L, List.of("garlic", "basil"), "Cook pasta", 4, true);
        when(recipeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(recipeRepository.saveAndFlush(existing)).thenReturn(existing);

        RecipeResponse response = recipeService.updateRecipe(new RecipeUpdateRequest(
                1L,
                null,
                "Toss with garlic and basil",
                null,
                false
        ));

        assertEquals(List.of("garlic", "basil"), existing.getIngredients());
        assertEquals("Toss with garlic and basil", existing.getInstructions());
        assertEquals(4, existing.getNumberOfServings());
        assertEquals(false, existing.getVegetarian());
        assertEquals(1L, response.id());
        assertEquals(List.of("garlic", "basil"), response.ingredients());
        assertEquals("Toss with garlic and basil", response.instructions());
        assertEquals(4, response.numberOfServings());
        assertEquals(false, response.vegetarian());
        verify(recipeRepository).saveAndFlush(existing);
    }

    @Test
    void updateRecipeReplacesAllFieldsWhenEveryFieldIsProvided() {
        Recipe existing = recipe(1L, List.of("garlic", "basil"), "Cook pasta", 4, true);
        when(recipeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(recipeRepository.saveAndFlush(existing)).thenReturn(existing);

        RecipeResponse response = recipeService.updateRecipe(new RecipeUpdateRequest(
                1L,
                List.of("zucchini", "almonds"),
                "Roast zucchini with almonds",
                2,
                false
        ));

        assertEquals(List.of("zucchini", "almonds"), response.ingredients());
        assertEquals("Roast zucchini with almonds", response.instructions());
        assertEquals(2, response.numberOfServings());
        assertEquals(false, response.vegetarian());
        verify(recipeRepository).saveAndFlush(existing);
    }

    @Test
    void updateRecipeLeavesExistingFieldsIntactWhenOptionalFieldsAreNull() {
        Recipe existing = recipe(1L, List.of("garlic", "basil"), "Cook pasta", 4, true);
        when(recipeRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(recipeRepository.saveAndFlush(existing)).thenReturn(existing);

        RecipeResponse response = recipeService.updateRecipe(new RecipeUpdateRequest(
                1L,
                null,
                null,
                null,
                null
        ));

        assertEquals(List.of("garlic", "basil"), response.ingredients());
        assertEquals("Cook pasta", response.instructions());
        assertEquals(4, response.numberOfServings());
        assertEquals(true, response.vegetarian());
        verify(recipeRepository).saveAndFlush(existing);
    }

    @Test
    void updateRecipeThrowsAndDoesNotFlushWhenRecipeIsMissing() {
        when(recipeRepository.findById(99L)).thenReturn(Optional.empty());

        RecipeNotFoundException failure = assertThrows(
                RecipeNotFoundException.class,
                () -> recipeService.updateRecipe(new RecipeUpdateRequest(
                        99L,
                        null,
                        "Cook pasta",
                        null,
                        null
                ))
        );

        assertEquals("Recipe not found with id: 99", failure.getMessage());
        verify(recipeRepository, never()).saveAndFlush(any(Recipe.class));
        verify(recipeRepository, never()).save(any(Recipe.class));
    }

    @Test
    void deleteRecipeDeletesFoundEntity() {
        Recipe existing = recipe(1L, List.of("garlic"), "Cook pasta", 4, true);
        when(recipeRepository.findById(1L)).thenReturn(Optional.of(existing));

        recipeService.deleteRecipe(1L);

        verify(recipeRepository).findById(1L);
        verify(recipeRepository).delete(existing);
    }

    @Test
    void deleteRecipeThrowsAndDoesNotDeleteWhenRecipeIsMissing() {
        when(recipeRepository.findById(99L)).thenReturn(Optional.empty());

        RecipeNotFoundException failure = assertThrows(
                RecipeNotFoundException.class,
                () -> recipeService.deleteRecipe(99L)
        );

        assertEquals("Recipe not found with id: 99", failure.getMessage());
        verify(recipeRepository, never()).delete(any(Recipe.class));
        verify(recipeRepository, never()).deleteById(any());
    }

    private static Recipe recipe(Long id,
                                 List<String> ingredients,
                                 String instructions,
                                 Integer numberOfServings,
                                 Boolean vegetarian) {
        return Recipe.builder()
                .id(id)
                .ingredients(ingredients)
                .instructions(instructions)
                .numberOfServings(numberOfServings)
                .vegetarian(vegetarian)
                .createdDate(CREATED)
                .lastModifiedDate(MODIFIED)
                .build();
    }
}
