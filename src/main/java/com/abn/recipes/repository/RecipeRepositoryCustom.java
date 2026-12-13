package com.abn.recipes.repository;

import com.abn.recipes.domain.Recipe;

import java.util.List;

public interface RecipeRepositoryCustom {

    List<Recipe> searchRecipe(List<String> inclusiveIngredients,
                              List<String> exclusiveIngredients,
                              String instructions,
                              Integer numberOfServings,
                              Boolean vegetarian);
}
