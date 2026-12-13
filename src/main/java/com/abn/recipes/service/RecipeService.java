package com.abn.recipes.service;

import com.abn.recipes.controller.domain.Recipe;
import com.abn.recipes.controller.dto.*;
import com.abn.recipes.exception.RecipeNotFoundException;
import com.abn.recipes.repository.RecipeRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RecipeService {

    private final RecipeRepository recipeRepository;

    public RecipeService(RecipeRepository recipeRepository) {
        this.recipeRepository = recipeRepository;
    }

    @Transactional(readOnly = true)
    public RecipeResponse getRecipe(Long id) {
        Recipe existingRecipe = recipeRepository.findById(id).orElseThrow(() -> new RecipeNotFoundException(id));
        return RecipeResponse.from(existingRecipe);
    }

    @Transactional(readOnly = true)
    public List<RecipeResponse> searchRecipes(RecipeSearchRequest recipeSearchRequest) {
        List<Recipe> recipes = recipeRepository.searchRecipe(recipeSearchRequest.getIngredients(),
                recipeSearchRequest.getInstructionSearchText(),
                recipeSearchRequest.getNumberOfServings(),
                recipeSearchRequest.getVegetarian());

        return recipes.stream()
                .map(RecipeResponse::from)
                .toList();
    }

    @Transactional
    public RecipeResponse addRecipe(RecipeAddRequest recipeAddRequest) {
        Recipe recipe = Recipe.builder()
                .ingredients(recipeAddRequest.getIngredients())
                .instructions(recipeAddRequest.getInstructions())
                .numberOfServings(recipeAddRequest.getNumberOfServings())
                .vegetarian(recipeAddRequest.getVegetarian())
                .build();

        recipe = recipeRepository.save(recipe);
        return RecipeResponse.from(recipe);
    }

    @Transactional
    public RecipeResponse updateRecipe(RecipeUpdateRequest recipeUpdateRequest) {

        Recipe existingRecipe = recipeRepository.findById(recipeUpdateRequest.getId()).orElseThrow(() -> new RecipeNotFoundException(recipeUpdateRequest.getId()));
        recipeUpdateRequest.mergeForPatch(existingRecipe);

        existingRecipe = recipeRepository.save(existingRecipe);
        return RecipeResponse.from(existingRecipe);
    }

    @Transactional
    public void deleteRecipe(Long id) {
        Recipe existingRecipe = recipeRepository.findById(id).orElseThrow(() -> new RecipeNotFoundException(id));
        recipeRepository.delete(existingRecipe);
    }
}
