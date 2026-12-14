package com.abn.recipes.dto;

import com.abn.recipes.domain.Recipe;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RecipeUpdateRequest(
        @NotNull(message = "is required")
        Long id,

        @Size(min = 1, message = "at least one ingredient is required")
        @Size(max = 30, message = "must contain at most 30 items")
        List<@NotBlank(message = "must not be blank") @Size(min = 3, message = "must be at least 3 characters") String> ingredients,

        @Size(min = 3, max = 1000, message = "must be between 3 and 1000 characters")
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
        String instructions,

        @Positive(message = "must be greater than zero")
        Integer numberOfServings,

        Boolean vegetarian
) {

    public void mergeForPatch(Recipe existingRecipe) {
        if (existingRecipe.getId().equals(id)) {
            if (ingredients != null) {
                existingRecipe.setIngredients(ingredients);
            }
            if (instructions != null) {
                existingRecipe.setInstructions(instructions);
            }
            if (numberOfServings != null) {
                existingRecipe.setNumberOfServings(numberOfServings);
            }
            if (vegetarian != null) {
                existingRecipe.setVegetarian(vegetarian);
            }
        }
    }
}
