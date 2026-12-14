package com.abn.recipes.controller;

import com.abn.recipes.dto.RecipeResponse;
import com.abn.recipes.service.RecipeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecipeController.class)
class RecipeControllerValidationTest {

    private static final Instant CREATED = Instant.parse("2024-05-01T10:15:30Z");
    private static final Instant MODIFIED = Instant.parse("2024-06-01T08:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecipeService recipeService;

    @Test
    void acceptsValidAddRequest() throws Exception {
        when(recipeService.addRecipe(any())).thenReturn(
                new RecipeResponse(1L, List.of("garlic", "basil"), "Cook pasta", 4, true, CREATED, MODIFIED)
        );

        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["garlic", "basil"],
                                  "instructions": "Cook pasta",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/recipes/1")))
                .andExpect(jsonPath("$.createdDate").value("2024-05-01T10:15:30Z"))
                .andExpect(jsonPath("$.lastModifiedDate").value("2024-06-01T08:00:00Z"));

        verify(recipeService).addRecipe(any());
    }

    @Test
    void rejectsAddRequestWithoutIngredients() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": [],
                                  "instructions": "Cook pasta",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void rejectsAddRequestWithoutIngredientsField() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "instructions": "Cook pasta",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void rejectsAddRequestWithNullIngredient() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["garlic", null],
                                  "instructions": "Cook pasta",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void acceptsAddRequestWithThirtyIngredients() throws Exception {
        when(recipeService.addRecipe(any())).thenReturn(
                new RecipeResponse(1L, List.of("garlic"), "Cook pasta", 4, true, CREATED, MODIFIED)
        );

        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": [%s],
                                  "instructions": "Cook pasta",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """.formatted(ingredientList(30))))
                .andExpect(status().isCreated());

        verify(recipeService).addRecipe(any());
    }

    @Test
    void rejectsAddRequestWithMoreThanThirtyIngredients() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": [%s],
                                  "instructions": "Cook pasta",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """.formatted(ingredientList(31))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", containsString("ingredients must contain at most 30 items")));

        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void rejectsAddRequestWithTooShortIngredient() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["ab"],
                                  "instructions": "Cook pasta",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void rejectsAddRequestWithTooShortInstructions() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["garlic"],
                                  "instructions": "ab",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void rejectsAddRequestWithTooLongInstructions() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["garlic"],
                                  "instructions": "%s",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """.formatted("a".repeat(1001))))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).addRecipe(any());
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 1000})
    void acceptsInstructionsAtLengthBoundaries(int length) throws Exception {
        when(recipeService.addRecipe(any())).thenReturn(
                new RecipeResponse(1L, List.of("garlic"), "a".repeat(length), 1, true, CREATED, MODIFIED)
        );

        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["abc"],
                                  "instructions": "%s",
                                  "numberOfServings": 1,
                                  "vegetarian": true
                                }
                                """.formatted("a".repeat(length))))
                .andExpect(status().isCreated());

        verify(recipeService).addRecipe(any());
    }

    @Test
    void rejectsAddRequestWithNonPositiveNumberOfServings() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["garlic"],
                                  "instructions": "Cook pasta",
                                  "numberOfServings": 0,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void rejectsAddRequestWithoutVegetarian() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["garlic"],
                                  "instructions": "Cook pasta",
                                  "numberOfServings": 4
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void reportsEveryViolationInErrorResponse() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["ab"],
                                  "instructions": "ab"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", containsString("ingredients[0] must be at least 3 characters")))
                .andExpect(jsonPath("$.detail", containsString("instructions must be between 3 and 1000 characters")))
                .andExpect(jsonPath("$.detail", containsString("numberOfServings is required")))
                .andExpect(jsonPath("$.detail", containsString("vegetarian is required")));

        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void acceptsValidUpdateRequest() throws Exception {
        when(recipeService.updateRecipe(any())).thenReturn(
                new RecipeResponse(1L, List.of("garlic"), "Cook pasta", 4, true, CREATED, MODIFIED)
        );

        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 1,
                                  "ingredients": ["garlic"],
                                  "instructions": "Cook pasta",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isOk());

        verify(recipeService).updateRecipe(any());
    }

    @Test
    void acceptsPartialUpdateRequest() throws Exception {
        when(recipeService.updateRecipe(any())).thenReturn(
                new RecipeResponse(1L, List.of("garlic"), "Cook pasta", 4, true, CREATED, MODIFIED)
        );

        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 1,
                                  "numberOfServings": 6
                                }
                                """))
                .andExpect(status().isOk());

        verify(recipeService).updateRecipe(any());
    }

    @Test
    void rejectsUpdateRequestWithInvalidFields() throws Exception {
        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 1,
                                  "ingredients": ["ab"],
                                  "instructions": "ab",
                                  "numberOfServings": -1
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).updateRecipe(any());
    }

    @Test
    void rejectsUpdateRequestWithMoreThanThirtyIngredients() throws Exception {
        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 1,
                                  "ingredients": [%s]
                                }
                                """.formatted(ingredientList(31))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", containsString("ingredients must contain at most 30 items")));

        verify(recipeService, never()).updateRecipe(any());
    }

    @Test
    void rejectsUpdateRequestWithEmptyIngredients() throws Exception {
        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 1,
                                  "ingredients": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).updateRecipe(any());
    }

    @Test
    void rejectsUpdateRequestWithBlankInstructions() throws Exception {
        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 1,
                                  "instructions": "    "
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).updateRecipe(any());
    }

    @Test
    void rejectsUpdateRequestWithoutId() throws Exception {
        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["garlic"],
                                  "instructions": "Cook pasta"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).updateRecipe(any());
    }

    private static String ingredientList(int count) {
        return IntStream.range(0, count)
                .mapToObj(index -> "\"item" + index + "\"")
                .collect(Collectors.joining(", "));
    }
}
