package com.abn.recipes.service;

import com.abn.recipes.controller.domain.Recipe;
import com.abn.recipes.controller.dto.RecipeResponse;
import com.abn.recipes.controller.dto.SearchRequest;
import com.abn.recipes.repository.RecipeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RecipeService {

    private final RecipeRepository recipeRepository;

    public RecipeService(RecipeRepository recipeRepository) {
        this.recipeRepository = recipeRepository;
    }

    public List<RecipeResponse> searchRecipes(SearchRequest searchRequest) {
        List<Recipe> recipes = recipeRepository.searchRecipe(searchRequest.getIngredients(),
                searchRequest.getInstructionSearchText(),
                searchRequest.getNumberOfServings(),
                searchRequest.getVegetarian());

        return recipes.stream()
                .map(RecipeResponse::from)
                .toList();
    }
}
