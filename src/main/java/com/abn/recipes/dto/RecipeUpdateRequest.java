package com.abn.recipes.dto;

import com.abn.recipes.domain.Recipe;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RecipeUpdateRequest(
        @Schema(description = "Identifier of the recipe to change.", example = "1")
        @NotNull(message = "is required")
        Long id,

        @Schema(description = "Replacement ingredient list, stored in this order. Omit to leave the stored list unchanged. Send 1 to 30 items. Each item is at least 3 characters.")
        @Size(min = 1, message = "at least one ingredient is required")
        @Size(max = 30, message = "must contain at most 30 items")
        List<@NotBlank(message = "must not be blank") @Size(min = 3, message = "must be at least 3 characters") String> ingredients,

        @Schema(description = "Replacement preparation steps. Omit to leave the stored steps unchanged. From 3 to 1000 characters.")
        @Size(min = 3, max = 1000, message = "must be between 3 and 1000 characters")
        @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
        String instructions,

        @Schema(description = "Replacement number of people the recipe serves. Omit to leave the stored count unchanged. Greater than zero.", example = "4")
        @Positive(message = "must be greater than zero")
        Integer numberOfServings,

        @Schema(description = "Replacement vegetarian flag. Omit to leave the stored value unchanged.", example = "true")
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
