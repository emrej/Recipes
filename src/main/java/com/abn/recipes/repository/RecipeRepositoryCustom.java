package com.abn.recipes.repository;

import com.abn.recipes.controller.domain.Recipe;

import java.util.List;

public interface RecipeRepositoryCustom {

    List<Recipe> searchRecipe(List<String> ingredients,
                              String instructions,
                              Integer numberOfServings,
                              Boolean vegetarian);
}
