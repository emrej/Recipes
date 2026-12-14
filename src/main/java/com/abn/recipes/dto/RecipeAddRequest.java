package com.abn.recipes.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RecipeAddRequest(
        @NotEmpty(message = "at least one ingredient is required")
        @Size(max = 30, message = "must contain at most 30 items")
        List<@NotBlank(message = "must not be blank") @Size(min = 3, message = "must be at least 3 characters") String> ingredients,

        @NotBlank(message = "must not be blank")
        @Size(min = 3, max = 1000, message = "must be between 3 and 1000 characters")
        String instructions,

        @NotNull(message = "is required")
        @Positive(message = "must be greater than zero")
        Integer numberOfServings,

        @NotNull(message = "is required")
        Boolean vegetarian
) {
}
