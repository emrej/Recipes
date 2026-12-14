package com.abn.recipes.dto;

import com.abn.recipes.domain.Recipe;

import java.util.List;

public record RecipeResponse(Long id,
                             List<String> ingredients,
                             String instructions,
                             Integer numberOfServings,
                             Boolean vegetarian) {

    public static RecipeResponse from(Recipe recipe) {

        return new RecipeResponse(
                recipe.getId(),
                List.copyOf(recipe.getIngredients()),
                recipe.getInstructions(),
                recipe.getNumberOfServings(),
                recipe.getVegetarian()
        );
    }
}
