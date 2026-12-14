package com.abn.recipes.controller;

import com.abn.recipes.dto.RecipeResponse;
import com.abn.recipes.dto.RecipeSearchRequest;
import com.abn.recipes.service.RecipeService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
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

    private static final Instant CREATED = Instant.parse("2024-05-01T10:15:30Z");
    private static final Instant MODIFIED = Instant.parse("2024-06-01T08:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecipeService recipeService;

    @Test
    void bindsSearchJsonBody() throws Exception {
        when(recipeService.searchRecipes(any(), any())).thenReturn(new PageImpl<>(
                List.of(new RecipeResponse(1L, List.of("garlic", "basil"), "Cook pasta", 4, true, CREATED, MODIFIED)),
                PageRequest.of(0, 20, Sort.by("id")),
                1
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
                .andExpect(jsonPath("$.content[0].ingredients[0]").value("garlic"))
                .andExpect(jsonPath("$.content[0].ingredients[1]").value("basil"))
                .andExpect(jsonPath("$.content[0].instructions").value("Cook pasta"))
                .andExpect(jsonPath("$.content[0].numberOfServings").value(4))
                .andExpect(jsonPath("$.content[0].vegetarian").value(true));

        var captor = ArgumentCaptor.forClass(RecipeSearchRequest.class);
        verify(recipeService).searchRecipes(captor.capture(), any());
        RecipeSearchRequest request = captor.getValue();
        assertEquals(List.of("garlic", "basil"), request.inclusiveIngredients());
        assertEquals(List.of("beef", "chicken breast"), request.exclusiveIngredients());
        assertEquals("pasta", request.instructionSearchText());
        assertEquals(4, request.numberOfServings());
        assertEquals(true, request.vegetarian());
    }

    @Test
    void bindsSearchJsonBodyWithoutIngredientLists() throws Exception {
        when(recipeService.searchRecipes(any(), any())).thenReturn(emptyPage());

        mockMvc.perform(post("/api/recipes/search")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "instructionSearchText": "pasta"
                                }
                                """))
                .andExpect(status().isOk());

        var captor = ArgumentCaptor.forClass(RecipeSearchRequest.class);
        verify(recipeService).searchRecipes(captor.capture(), any());
        RecipeSearchRequest request = captor.getValue();
        assertNull(request.inclusiveIngredients());
        assertNull(request.exclusiveIngredients());
    }

    @Test
    void bindsPagingRequestParameters() throws Exception {
        when(recipeService.searchRecipes(any(), any())).thenReturn(emptyPage());

        mockMvc.perform(post("/api/recipes/search")
                        .contentType(APPLICATION_JSON)
                        .param("page", "1")
                        .param("size", "2")
                        .param("sort", "numberOfServings,desc")
                        .content("{}"))
                .andExpect(status().isOk());

        Pageable pageable = capturedPageable();
        assertEquals(1, pageable.getPageNumber());
        assertEquals(2, pageable.getPageSize());
        assertEquals(Sort.by(Sort.Order.desc("numberOfServings")), pageable.getSort());
    }

    @Test
    void capsThePageSizeAtTheConfiguredMaximum() throws Exception {
        when(recipeService.searchRecipes(any(), any())).thenReturn(emptyPage());

        mockMvc.perform(post("/api/recipes/search")
                        .contentType(APPLICATION_JSON)
                        .param("size", "500")
                        .content("{}"))
                .andExpect(status().isOk());

        assertEquals(100, capturedPageable().getPageSize());
    }

    @Test
    void pagesByIdWithoutPagingRequestParameters() throws Exception {
        when(recipeService.searchRecipes(any(), any())).thenReturn(emptyPage());

        mockMvc.perform(post("/api/recipes/search")
                        .contentType(APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        Pageable pageable = capturedPageable();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
        assertEquals(Sort.by(Sort.Order.asc("id")), pageable.getSort());
    }

    @Test
    void exposesPagingMetadataNextToTheContent() throws Exception {
        when(recipeService.searchRecipes(any(), any())).thenReturn(new PageImpl<>(
                List.of(new RecipeResponse(3L, List.of("feta"), "Chop the cucumber", 2, true, CREATED, MODIFIED)),
                PageRequest.of(1, 2, Sort.by("id")),
                5
        ));

        mockMvc.perform(post("/api/recipes/search")
                        .contentType(APPLICATION_JSON)
                        .param("page", "1")
                        .param("size", "2")
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(3))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.totalElements").value(5))
                .andExpect(jsonPath("$.page.totalPages").value(3));
    }

    private Pageable capturedPageable() {
        var captor = ArgumentCaptor.forClass(Pageable.class);
        verify(recipeService).searchRecipes(any(), captor.capture());
        return captor.getValue();
    }

    private PageImpl<RecipeResponse> emptyPage() {
        return new PageImpl<>(List.of(), PageRequest.of(0, 20, Sort.by("id")), 0);
    }
}
