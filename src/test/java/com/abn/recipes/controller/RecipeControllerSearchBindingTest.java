package com.abn.recipes.controller;

import com.abn.recipes.dto.RecipeResponse;
import com.abn.recipes.dto.RecipeSearchRequest;
import com.abn.recipes.service.RecipeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecipeController.class)
class RecipeControllerSearchBindingTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecipeService recipeService;

    @Test
    void bindsSearchJsonBody() throws Exception {
        when(recipeService.searchRecipes(any())).thenReturn(List.of(
                new RecipeResponse(1L, List.of("garlic", "basil"), "Cook pasta", 4, true)
        ));

        mockMvc.perform(post("/api/recipes/search")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "inclusiveIngredients": ["garlic", "basil"],
                                  "exclusiveIngredients": ["beef", "chicken breast"],
                                  "instructionSearchText": "pasta",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$[0].ingredients[0]").value("garlic"))
                .andExpect(jsonPath("$[0].ingredients[1]").value("basil"))
                .andExpect(jsonPath("$[0].instructions").value("Cook pasta"))
                .andExpect(jsonPath("$[0].numberOfServings").value(4))
                .andExpect(jsonPath("$[0].vegetarian").value(true));

        var captor = org.mockito.ArgumentCaptor.forClass(RecipeSearchRequest.class);
        verify(recipeService).searchRecipes(captor.capture());
        RecipeSearchRequest request = captor.getValue();
        assertEquals(List.of("garlic", "basil"), request.getInclusiveIngredients());
        assertEquals(List.of("beef", "chicken breast"), request.getExclusiveIngredients());
        assertEquals("pasta", request.getInstructionSearchText());
        assertEquals(4, request.getNumberOfServings());
        assertEquals(true, request.getVegetarian());
    }

    @Test
    void bindsSearchJsonBodyWithoutIngredientLists() throws Exception {
        when(recipeService.searchRecipes(any())).thenReturn(List.of());

        mockMvc.perform(post("/api/recipes/search")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "instructionSearchText": "pasta"
                                }
                                """))
                .andExpect(status().isOk());

        var captor = org.mockito.ArgumentCaptor.forClass(RecipeSearchRequest.class);
        verify(recipeService).searchRecipes(captor.capture());
        RecipeSearchRequest request = captor.getValue();
        assertNull(request.getInclusiveIngredients());
        assertNull(request.getExclusiveIngredients());
    }
}
