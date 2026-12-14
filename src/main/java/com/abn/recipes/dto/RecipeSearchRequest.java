package com.abn.recipes.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record RecipeSearchRequest(
        @Schema(description = "Every listed ingredient must be present. Repeat the parameter once per ingredient. Matching is case-insensitive and exact, so garlic does not match garam masala. Omit to require no particular ingredient.", example = "garlic")
        List<String> inclusiveIngredients,

        @Schema(description = "Drops a recipe that contains any listed ingredient. Repeat the parameter once per ingredient. Matching is case-insensitive and exact. Omit to exclude nothing.", example = "beef")
        List<String> exclusiveIngredients,

        @Schema(description = "Case-insensitive text that must occur in the instructions. Backslash, percent, and underscore match as plain text. Omit to ignore the instructions.", example = "oven")
        String instructionSearchText,

        @Schema(description = "Returns recipes that serve at least this many people. Omit, or send a value below 1, to apply no servings filter.", example = "4")
        Integer numberOfServings,

        @Schema(description = "When set, keeps only recipes with this vegetarian flag. Omit to include both.", example = "true")
        Boolean vegetarian
) {
}
