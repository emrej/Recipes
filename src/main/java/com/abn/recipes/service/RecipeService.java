package com.abn.recipes.service;

import com.abn.recipes.domain.Recipe;
import com.abn.recipes.dto.RecipeAddRequest;
import com.abn.recipes.dto.RecipeResponse;
import com.abn.recipes.dto.RecipeSearchRequest;
import com.abn.recipes.dto.RecipeUpdateRequest;
import com.abn.recipes.exception.RecipeNotFoundException;
import com.abn.recipes.repository.RecipeRepository;
import io.micrometer.core.annotation.Timed;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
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
    @Timed(value = "recipe.search", description = "Recipe search duration")
    public Page<RecipeResponse> searchRecipes(RecipeSearchRequest recipeSearchRequest, Pageable pageable) {
        Page<Recipe> recipes = recipeRepository.searchRecipe(
                recipeSearchRequest.getInclusiveIngredients(),
                recipeSearchRequest.getExclusiveIngredients(),
                recipeSearchRequest.getInstructionSearchText(),
                recipeSearchRequest.getNumberOfServings(),
                recipeSearchRequest.getVegetarian(),
                pageable
        );

        return recipes.map(RecipeResponse::from);
    }

    @Transactional
    public RecipeResponse addRecipe(RecipeAddRequest recipeAddRequest) {
        log.info("addRecipe started");
        Recipe recipe = Recipe.builder()
                .ingredients(recipeAddRequest.getIngredients())
                .instructions(recipeAddRequest.getInstructions())
                .numberOfServings(recipeAddRequest.getNumberOfServings())
                .vegetarian(recipeAddRequest.getVegetarian())
                .build();

        recipe = recipeRepository.save(recipe);
        log.info("addRecipe finished id={}", recipe.getId());
        return RecipeResponse.from(recipe);
    }

    @Transactional
    public RecipeResponse updateRecipe(RecipeUpdateRequest recipeUpdateRequest) {
        log.info("updateRecipe started id={}", recipeUpdateRequest.getId());
        Recipe existingRecipe = recipeRepository.findById(recipeUpdateRequest.getId()).orElseThrow(() -> new RecipeNotFoundException(recipeUpdateRequest.getId()));
        recipeUpdateRequest.mergeForPatch(existingRecipe);

        existingRecipe = recipeRepository.save(existingRecipe);
        log.info("updateRecipe finished id={}", existingRecipe.getId());
        return RecipeResponse.from(existingRecipe);
    }

    @Transactional
    public void deleteRecipe(Long id) {
        log.info("deleteRecipe started id={}", id);
        Recipe existingRecipe = recipeRepository.findById(id).orElseThrow(() -> new RecipeNotFoundException(id));
        recipeRepository.delete(existingRecipe);
        log.info("deleteRecipe finished id={}", id);
    }
}
