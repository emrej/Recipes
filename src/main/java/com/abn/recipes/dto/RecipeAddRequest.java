package com.abn.recipes.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RecipeAddRequest(
        @Schema(description = "Ingredients in the order to store them. Send 1 to 30 items. Each item is at least 3 characters.")
        @NotEmpty(message = "at least one ingredient is required")
        @Size(max = 30, message = "must contain at most 30 items")
        List<@NotBlank(message = "must not be blank") @Size(min = 3, message = "must be at least 3 characters") String> ingredients,

        @Schema(description = "Preparation steps, from 3 to 1000 characters.")
        @NotBlank(message = "must not be blank")
        @Size(min = 3, max = 1000, message = "must be between 3 and 1000 characters")
        String instructions,

        @Schema(description = "How many people the recipe serves. Greater than zero.", example = "4")
        @NotNull(message = "is required")
        @Positive(message = "must be greater than zero")
        Integer numberOfServings,

        @Schema(description = "True when the recipe is vegetarian.", example = "true")
        @NotNull(message = "is required")
        Boolean vegetarian
) {
}
