package com.abn.recipes.controller;

import com.abn.recipes.controller.dto.RecipeAddRequest;
import com.abn.recipes.controller.dto.RecipeResponse;
import com.abn.recipes.controller.dto.RecipeUpdateRequest;
import com.abn.recipes.controller.dto.RecipeSearchRequest;
import com.abn.recipes.service.RecipeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/recipes")
@Tag(name = "Recipes", description = "Adding, updating, removing and fetching recipes")
public class RecipeController {

    private final RecipeService recipeService;

    RecipeController(RecipeService recipeService) {
        this.recipeService = recipeService;
    }

    @PostMapping(value = "/search", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Filters and searches in recipes",
            description = "Returns filtered recipes according to attributes and allows for detailed searching in instructions"
    )
    public List<RecipeResponse> searchRecipes(@RequestBody RecipeSearchRequest recipeSearchRequest) {
        return recipeService.searchRecipes(recipeSearchRequest);
    }

    @PostMapping(value = "/", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Adds a new recipe in recipes",
            description = "Adds a new recipe in recipes"
    )
    public ResponseEntity<RecipeResponse> addRecipe(@RequestBody RecipeAddRequest recipeAddRequest) {
        RecipeResponse recipeResponse = recipeService.addRecipe(recipeAddRequest);
        return ResponseEntity.ok(recipeResponse);
    }

    @PatchMapping(value = "/", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Updates an existing recipe in recipes",
            description = "Updates an existing recipe in recipes"
    )
    public ResponseEntity<RecipeResponse> updateRecipe(@RequestBody RecipeUpdateRequest recipeUpdateRequest) {
        RecipeResponse recipeResponse = recipeService.updateRecipe(recipeUpdateRequest);
        return ResponseEntity.ok(recipeResponse);
    }


}
