package com.abn.recipes.controller;

import com.abn.recipes.dto.RecipeAddRequest;
import com.abn.recipes.dto.RecipeResponse;
import com.abn.recipes.dto.RecipeSearchRequest;
import com.abn.recipes.dto.RecipeUpdateRequest;
import com.abn.recipes.service.RecipeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@Validated
@RestController
@RequestMapping("/api/recipes")
@Tag(name = "Recipes", description = "Adding, updating, removing and fetching recipes")
public class RecipeController {

    private final RecipeService recipeService;

    RecipeController(RecipeService recipeService) {
        this.recipeService = recipeService;
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Retrieves one recipe with id",
            description = "Retrieves one recipe with id"
    )
    public ResponseEntity<RecipeResponse> getRecipe(
            @Parameter(description = "Identifier of the recipe.", example = "1") @PathVariable Long id) {
        RecipeResponse recipeResponse = recipeService.getRecipe(id);
        return ResponseEntity.ok(recipeResponse);
    }

    @GetMapping(value = "/search", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Filters and searches in recipes",
            description = "Returns filtered recipes according to query parameters and allows for detailed searching in instructions. "
                    + "Repeat inclusiveIngredients and exclusiveIngredients once per value. "
                    + "Results are paged through the page, size and sort request parameters"
    )
    @Parameter(name = "page", in = ParameterIn.QUERY, description = "Zero-based page index. Defaults to 0. A non-numeric value is read as 0.", example = "0")
    @Parameter(name = "size", in = ParameterIn.QUERY, description = "Number of recipes on the page. Defaults to 20 and cannot exceed 100. A non-numeric value is read as the default.", example = "20")
    @Parameter(name = "sort", in = ParameterIn.QUERY, description = "Sort as property,direction. Defaults to id,asc. For example, numberOfServings,desc.", example = "id,asc")
    public PagedModel<RecipeResponse> searchRecipes(@ParameterObject @ModelAttribute RecipeSearchRequest recipeSearchRequest,
                                                    @Parameter(hidden = true)
                                                    @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return new PagedModel<>(recipeService.searchRecipes(recipeSearchRequest, pageable));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Adds a new recipe in recipes",
            description = "Adds a new recipe in recipes"
    )
    public ResponseEntity<RecipeResponse> addRecipe(@Valid @RequestBody RecipeAddRequest recipeAddRequest) {
        RecipeResponse recipeResponse = recipeService.addRecipe(recipeAddRequest);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(recipeResponse.id())
                .toUri();
        return ResponseEntity.created(location).body(recipeResponse);
    }

    @PatchMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Updates an existing recipe in recipes",
            description = "Updates an existing recipe in recipes. A stale concurrent update returns 409."
    )
    public ResponseEntity<RecipeResponse> updateRecipe(@Valid @RequestBody RecipeUpdateRequest recipeUpdateRequest) {
        RecipeResponse recipeResponse = recipeService.updateRecipe(recipeUpdateRequest);
        return ResponseEntity.ok(recipeResponse);
    }

    @DeleteMapping(value = "/{id}")
    @Operation(
            summary = "Deletes an existing recipe in recipes",
            description = "Deletes an existing recipe in recipes"
    )
    public ResponseEntity<Void> deleteRecipe(
            @Parameter(description = "Identifier of the recipe.", example = "1") @PathVariable Long id) {
        recipeService.deleteRecipe(id);
        return ResponseEntity.noContent().build();
    }

}
