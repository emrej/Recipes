package com.abn.recipes.controller;

import com.abn.recipes.domain.Recipe;
import com.abn.recipes.repository.RecipeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RecipeSearchEndToEndTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RecipeRepository recipeRepository;

    @Test
    void searchReturnsRecipesMatchingTheVegetarianFlag() throws Exception {
        search("vegetarian", "true")
                .andExpect(jsonPath("$.content[*].id", contains(1, 3, 5)))
                .andExpect(jsonPath("$.content[*].vegetarian", everyItem(is(true))))
                .andExpect(jsonPath("$.page.totalElements").value(3));

        search("vegetarian", "false")
                .andExpect(jsonPath("$.content[*].id", contains(2, 4)))
                .andExpect(jsonPath("$.content[*].vegetarian", everyItem(is(false))))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    void searchReturnsRecipesThatServeAtLeastTheRequestedNumber() throws Exception {
        search("numberOfServings", "4")
                .andExpect(jsonPath("$.content[*].id", contains(1, 2, 4)))
                .andExpect(jsonPath("$.content[*].numberOfServings", contains(4, 4, 6)))
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }

    @Test
    void searchAppliesEveryInclusiveAndExclusiveIngredient() throws Exception {
        search("inclusiveIngredients", "garlic", "inclusiveIngredients", "basil")
                .andExpect(jsonPath("$.content[*].id", contains(1)))
                .andExpect(jsonPath("$.page.totalElements").value(1));

        search("exclusiveIngredients", "garlic", "exclusiveIngredients", "beef")
                .andExpect(jsonPath("$.content[*].id", contains(3, 5)))
                .andExpect(jsonPath("$.page.totalElements").value(2));

        search(
                "inclusiveIngredients", "olive oil",
                "inclusiveIngredients", "tomato",
                "exclusiveIngredients", "garlic",
                "exclusiveIngredients", "beef"
        )
                .andExpect(jsonPath("$.content[*].id", contains(3)))
                .andExpect(jsonPath("$.content[0].ingredients", hasItem("olive oil")))
                .andExpect(jsonPath("$.content[0].ingredients", hasItem("tomato")))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void searchIncludesOrExcludesRecipesByIngredient() throws Exception {
        search("inclusiveIngredients", "Garlic")
                .andExpect(jsonPath("$.content[*].id", contains(1, 2)))
                .andExpect(jsonPath("$.content[0].ingredients", hasItem("garlic")))
                .andExpect(jsonPath("$.content[1].ingredients", hasItem("garlic")))
                .andExpect(jsonPath("$.page.totalElements").value(2));

        search("exclusiveIngredients", "Garlic")
                .andExpect(jsonPath("$.content[*].id", contains(3, 4, 5)))
                .andExpect(jsonPath("$.content[*].ingredients", everyItem(not(hasItem("garlic")))))
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }

    @Test
    void searchReturnsAllVegetarianRecipes() throws Exception {
        search("vegetarian", "true")
                .andExpect(jsonPath("$.content[*].id", contains(1, 3, 5)))
                .andExpect(jsonPath("$.content[*].vegetarian", everyItem(is(true))))
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }

    @Test
    @Transactional
    void searchReturnsRecipesThatServeFourAndIncludePotatoes() throws Exception {
        Recipe fourServings = store(List.of("potatoes"), "Boil the potatoes until tender", 4, true);
        Recipe sixServings = store(List.of("potatoes", "butter"), "Roast the potatoes until browned", 6, false);
        store(List.of("potatoes"), "Fry a small portion of potatoes", 2, true);

        search("numberOfServings", "4", "inclusiveIngredients", "potatoes")
                .andExpect(jsonPath("$.content[*].id", contains(fourServings.getId().intValue(), sixServings.getId().intValue())))
                .andExpect(jsonPath("$.content[*].ingredients", everyItem(hasItem("potatoes"))))
                .andExpect(jsonPath("$.content[*].numberOfServings", contains(4, 6)))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    @Test
    @Transactional
    void searchReturnsRecipesWithoutSalmonWhoseInstructionsMentionOven() throws Exception {
        Recipe baked = store(List.of("butter"), "Bake in the oven until golden", 2, true);
        store(List.of("salmon"), "Roast the salmon in the oven", 2, false);
        store(List.of("salmon"), "Poach the salmon gently", 2, false);

        search("exclusiveIngredients", "salmon", "instructionSearchText", "oven")
                .andExpect(jsonPath("$.content[*].id", contains(baked.getId().intValue())))
                .andExpect(jsonPath("$.content[0].instructions", containsStringIgnoringCase("oven")))
                .andExpect(jsonPath("$.content[0].ingredients", not(hasItem("salmon"))))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void searchReturnsRecipesWhoseInstructionsContainTheText() throws Exception {
        search("instructionSearchText", "Stock")
                .andExpect(jsonPath("$.content[*].id", contains(4, 5)))
                .andExpect(jsonPath("$.content[0].instructions", containsStringIgnoringCase("stock")))
                .andExpect(jsonPath("$.content[1].instructions", containsStringIgnoringCase("stock")))
                .andExpect(jsonPath("$.page.totalElements").value(2));
    }

    private Recipe store(List<String> ingredients, String instructions, int numberOfServings, boolean vegetarian) {
        return recipeRepository.saveAndFlush(Recipe.builder()
                .ingredients(ingredients)
                .instructions(instructions)
                .numberOfServings(numberOfServings)
                .vegetarian(vegetarian)
                .build());
    }

    private ResultActions search(String... nameAndValue) throws Exception {
        var request = get("/api/recipes/search").param("sort", "id");
        for (int index = 0; index < nameAndValue.length; index += 2) {
            request.param(nameAndValue[index], nameAndValue[index + 1]);
        }
        return mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_JSON));
    }
}
