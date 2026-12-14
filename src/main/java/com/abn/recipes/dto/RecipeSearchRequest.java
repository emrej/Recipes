package com.abn.recipes.dto;

import java.util.List;

public record RecipeSearchRequest(List<String> inclusiveIngredients,
                                   List<String> exclusiveIngredients,
                                   String instructionSearchText,
                                   Integer numberOfServings,
                                   Boolean vegetarian) {
}
