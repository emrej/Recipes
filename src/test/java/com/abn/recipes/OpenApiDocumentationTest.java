package com.abn.recipes;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publishesFieldDescriptions() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.schemas.RecipeAddRequest.properties.instructions.description",
                        containsString("3 to 1000")))
                .andExpect(jsonPath("$.components.schemas.RecipeUpdateRequest.properties.ingredients.description",
                        containsString("Omit to leave")))
                .andExpect(jsonPath("$.components.schemas.RecipeResponse.properties.createdDate.description",
                        containsString("leave this instant unchanged")))
                .andExpect(jsonPath("$.paths['/api/recipes/{id}'].get.parameters[0].description")
                        .value("Identifier of the recipe."))
                .andExpect(jsonPath("$.paths['/api/recipes/search'].get.parameters[?(@.name=='inclusiveIngredients')].description",
                        hasItem(containsString("case-insensitive and exact"))))
                .andExpect(jsonPath("$.paths['/api/recipes/search'].get.parameters[?(@.name=='exclusiveIngredients')].description",
                        hasItem(containsString("any listed ingredient"))))
                .andExpect(jsonPath("$.paths['/api/recipes/search'].get.parameters[?(@.name=='page')].description",
                        hasItem(containsString("Zero-based"))))
                .andExpect(jsonPath("$.paths['/api/recipes/search'].get.parameters[?(@.name=='size')].description",
                        hasItem(containsString("cannot exceed 100"))))
                .andExpect(jsonPath("$.paths['/api/recipes/search'].get.parameters[?(@.name=='sort')].description",
                        hasItem(containsString("id,asc"))))
                .andExpect(jsonPath("$.paths['/api/recipes/search'].get.parameters[?(@.name=='pageable')]")
                        .doesNotExist());
    }
}
