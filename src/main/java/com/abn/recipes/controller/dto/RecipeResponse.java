package com.abn.recipes.controller.dto;

import com.abn.recipes.controller.domain.Recipe;

import java.util.List;

public record RecipeResponse(Long id,
                             List<String> ingredients,
                             String instructions,
                             Integer numberOfServings,
                             Boolean vegetarian) {

    public static RecipeResponse from(Recipe recipe) {

        return new RecipeResponse(
                recipe.getId(),
                recipe.getIngredients(),
                recipe.getInstructions(),
                recipe.getNumberOfServings(),
                recipe.getVegetarian()
        );
    }
}
