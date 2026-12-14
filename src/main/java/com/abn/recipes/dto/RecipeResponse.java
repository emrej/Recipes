package com.abn.recipes.dto;

import com.abn.recipes.domain.Recipe;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

public record RecipeResponse(
        @Schema(description = "Identifier assigned when the recipe was created.", example = "1")
        Long id,

        @Schema(description = "Ingredients in stored order.", example = "garlic")
        List<String> ingredients,

        @Schema(description = "Preparation steps.", example = "Cook the spaghetti until al dente.")
        String instructions,

        @Schema(description = "How many people the recipe serves.", example = "4")
        Integer numberOfServings,

        @Schema(description = "True when the recipe is vegetarian.", example = "true")
        Boolean vegetarian,

        @Schema(description = "When the recipe was created. Later updates leave this instant unchanged.", example = "2024-05-01T10:15:30Z")
        Instant createdDate,

        @Schema(description = "When the recipe was created or last updated.", example = "2024-06-01T08:00:00Z")
        Instant lastModifiedDate
) {

    public static RecipeResponse from(Recipe recipe) {

        return new RecipeResponse(
                recipe.getId(),
                List.copyOf(recipe.getIngredients()),
                recipe.getInstructions(),
                recipe.getNumberOfServings(),
                recipe.getVegetarian(),
                recipe.getCreatedDate(),
                recipe.getLastModifiedDate()
        );
    }
}
