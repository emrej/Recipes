package com.abn.recipes.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RecipeCrudEndToEndTest {

    private static final String SPAGHETTI_INSTRUCTIONS =
            "Cook the spaghetti until al dente. Saute garlic in olive oil, add cherry tomatoes and basil, then toss with the pasta.";

    @Autowired
    private MockMvc mockMvc;

    @Test
    @Transactional
    void addRecipeStoresTheRecipeAndReturnsIt() throws Exception {
        ResultActions created = mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["potatoes", "butter"],
                                  "instructions": "Boil the potatoes until tender",
                                  "numberOfServings": 4,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(APPLICATION_JSON));

        int id = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.id");

        created.andExpect(header().string("Location", endsWith("/api/recipes/" + id)))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.ingredients", contains("potatoes", "butter")))
                .andExpect(jsonPath("$.instructions").value("Boil the potatoes until tender"))
                .andExpect(jsonPath("$.numberOfServings").value(4))
                .andExpect(jsonPath("$.vegetarian").value(true))
                .andExpect(jsonPath("$.createdDate").exists())
                .andExpect(jsonPath("$.lastModifiedDate").exists());

        mockMvc.perform(get("/api/recipes/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.ingredients", contains("potatoes", "butter")))
                .andExpect(jsonPath("$.instructions").value("Boil the potatoes until tender"))
                .andExpect(jsonPath("$.numberOfServings").value(4))
                .andExpect(jsonPath("$.vegetarian").value(true));
    }

    @Test
    void getRecipeReturnsTheStoredRecipe() throws Exception {
        mockMvc.perform(get("/api/recipes/1"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.ingredients", contains(
                        "spaghetti", "cherry tomatoes", "garlic", "basil", "olive oil")))
                .andExpect(jsonPath("$.instructions").value(SPAGHETTI_INSTRUCTIONS))
                .andExpect(jsonPath("$.numberOfServings").value(4))
                .andExpect(jsonPath("$.vegetarian").value(true))
                .andExpect(jsonPath("$.createdDate").exists())
                .andExpect(jsonPath("$.lastModifiedDate").exists());
    }

    @Test
    void getRecipeReportsAMissingRecipe() throws Exception {
        mockMvc.perform(get("/api/recipes/99999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Recipe not found with id: 99999"));
    }

    @Test
    @Transactional
    void updateRecipeReplacesOnlyThePatchedFields() throws Exception {
        String createdDate = JsonPath.read(
                mockMvc.perform(get("/api/recipes/1"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(),
                "$.createdDate");

        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 1,
                                  "instructions": "Toss the pasta with garlic and basil",
                                  "vegetarian": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.ingredients", contains(
                        "spaghetti", "cherry tomatoes", "garlic", "basil", "olive oil")))
                .andExpect(jsonPath("$.instructions").value("Toss the pasta with garlic and basil"))
                .andExpect(jsonPath("$.numberOfServings").value(4))
                .andExpect(jsonPath("$.vegetarian").value(false))
                .andExpect(jsonPath("$.createdDate").value(createdDate));

        mockMvc.perform(get("/api/recipes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingredients", contains(
                        "spaghetti", "cherry tomatoes", "garlic", "basil", "olive oil")))
                .andExpect(jsonPath("$.instructions").value("Toss the pasta with garlic and basil"))
                .andExpect(jsonPath("$.numberOfServings").value(4))
                .andExpect(jsonPath("$.vegetarian").value(false))
                .andExpect(jsonPath("$.createdDate").value(createdDate));
    }

    @Test
    @Transactional
    void updateRecipeReplacesIngredientsAndServings() throws Exception {
        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 1,
                                  "ingredients": ["zucchini", "almonds"],
                                  "numberOfServings": 2
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$.ingredients", contains("zucchini", "almonds")))
                .andExpect(jsonPath("$.numberOfServings").value(2))
                .andExpect(jsonPath("$.instructions").value(SPAGHETTI_INSTRUCTIONS))
                .andExpect(jsonPath("$.vegetarian").value(true));

        mockMvc.perform(get("/api/recipes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ingredients", contains("zucchini", "almonds")))
                .andExpect(jsonPath("$.numberOfServings").value(2))
                .andExpect(jsonPath("$.instructions").value(SPAGHETTI_INSTRUCTIONS))
                .andExpect(jsonPath("$.vegetarian").value(true));
    }

    @Test
    void updateRecipeReportsAMissingRecipe() throws Exception {
        mockMvc.perform(patch("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 99999,
                                  "numberOfServings": 2
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Recipe not found with id: 99999"));
    }

    @Test
    void deleteRecipeReportsAMissingRecipe() throws Exception {
        mockMvc.perform(delete("/api/recipes/99999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Recipe not found with id: 99999"));
    }

    @Test
    @Transactional
    void deleteRecipeRemovesTheStoredRecipe() throws Exception {
        ResultActions created = mockMvc.perform(post("/api/recipes")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "ingredients": ["bread flour"],
                                  "instructions": "Bake the new loaf until crusty",
                                  "numberOfServings": 1,
                                  "vegetarian": true
                                }
                                """))
                .andExpect(status().isCreated());

        int id = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.id");

        mockMvc.perform(delete("/api/recipes/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/recipes/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Recipe not found with id: " + id));
    }
}
