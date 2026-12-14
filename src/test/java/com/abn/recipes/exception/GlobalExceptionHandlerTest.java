package com.abn.recipes.exception;

import com.abn.recipes.controller.RecipeController;
import com.abn.recipes.domain.Recipe;
import com.abn.recipes.service.RecipeService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.http.MediaType.TEXT_PLAIN;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RecipeController.class)
@ExtendWith(OutputCaptureExtension.class)
class GlobalExceptionHandlerTest {

    private static final String UUID_PATTERN = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecipeService recipeService;

    @Test
    void reportsUnexpectedFailureAsProblemDetailWithErrorId(CapturedOutput output) throws Exception {
        when(recipeService.getRecipe(eq(1L))).thenThrow(new IllegalStateException("connection pool exhausted"));

        mockMvc.perform(get("/api/recipes/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errorId", matchesPattern(UUID_PATTERN)))
                .andExpect(jsonPath("$.detail", containsString("Unexpected error")));

        assertTrue(output.getOut().contains("GET /api/recipes/1 -> 500"));
        assertTrue(output.getOut().contains("connection pool exhausted"));
    }

    @Test
    void keepsTheUnexpectedFailureCauseOutOfTheResponse() throws Exception {
        when(recipeService.getRecipe(eq(1L))).thenThrow(new IllegalStateException("jdbc:h2:mem:recipes credentials"));

        mockMvc.perform(get("/api/recipes/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(not(containsString("credentials"))));
    }

    @Test
    void keepsTheIllegalArgumentCauseOutOfTheResponseButLogsIt(CapturedOutput output) throws Exception {
        when(recipeService.getRecipe(eq(1L)))
                .thenThrow(new IllegalArgumentException("sort property 'internalColumn' is not mapped"));

        mockMvc.perform(get("/api/recipes/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Bad request"))
                .andExpect(content().string(not(containsString("internalColumn"))));

        assertTrue(output.getOut().contains("GET /api/recipes/1 -> 400"));
        assertTrue(output.getOut().contains("sort property 'internalColumn' is not mapped"));
    }

    @Test
    void leavesSpringMvcExceptionsToTheDefaultResolvers() throws Exception {
        mockMvc.perform(put("/api/recipes/1"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void reportsAStaleUpdateAsConflictWithoutTheCause(CapturedOutput output) throws Exception {
        when(recipeService.updateRecipe(any()))
                .thenThrow(new ObjectOptimisticLockingFailureException(
                        Recipe.class,
                        1L,
                        new IllegalStateException("row was updated or deleted by another transaction")
                ));

        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"id": 1, "numberOfServings": 4}
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Recipe was modified concurrently with id: 1"))
                .andExpect(content().string(not(containsString("row was updated or deleted"))));

        assertTrue(output.getOut().contains("PATCH /api/recipes -> 409 (Recipe was modified concurrently with id: 1)"));
        assertTrue(output.getOut().contains("row was updated or deleted by another transaction"));
    }

    @Test
    void logsNotFoundAsWarning(CapturedOutput output) throws Exception {
        when(recipeService.getRecipe(eq(404L))).thenThrow(new RecipeNotFoundException(404L));

        mockMvc.perform(get("/api/recipes/404"))
                .andExpect(status().isNotFound());

        assertTrue(output.getOut().contains("WARN"));
        assertTrue(output.getOut().contains("GET /api/recipes/404 -> 404 (Recipe not found with id: 404)"));
    }

    @Test
    void logsValidationFailureWithEveryViolation(CapturedOutput output) throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["ab"],
                                  "instructions": "ab"
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertTrue(output.getOut().contains("POST /api/recipes -> 400"));
        assertTrue(output.getOut().contains("ingredients[0] must be at least 3 characters"));
        assertTrue(output.getOut().contains("vegetarian is required"));
    }

    @Test
    void logsMalformedBodyCauseWithoutLeakingItToTheClient(CapturedOutput output) throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request body is missing or malformed"));

        assertTrue(output.getOut().contains("POST /api/recipes -> 400"));
        assertTrue(output.getOut().contains("was expecting double-quote to start property name"));
    }

    @Test
    void reportsANonNumericRecipeIdAsBadRequest(CapturedOutput output) throws Exception {
        mockMvc.perform(get("/api/recipes/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid value for 'id'"));

        assertTrue(output.getOut().contains("GET /api/recipes/abc -> 400"));
        assertTrue(output.getOut().contains("invalid value 'abc' for 'id'"));
        verify(recipeService, never()).getRecipe(any());
    }

    @Test
    void reportsAMissingRequestBodyAsBadRequest(CapturedOutput output) throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Request body is missing or malformed"));

        assertTrue(output.getOut().contains("POST /api/recipes -> 400"));
        assertTrue(output.getOut().contains("Required request body is missing"));
        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void rejectsAnUnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(TEXT_PLAIN)
                        .content("not json"))
                .andExpect(status().isUnsupportedMediaType());

        verify(recipeService, never()).addRecipe(any());
    }

    @Test
    void doesNotInvokeTheServiceWhenValidationFails() throws Exception {
        mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(recipeService, never()).addRecipe(any());
    }
}
