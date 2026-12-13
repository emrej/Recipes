package com.abn.recipes.controller.dto;

import com.abn.recipes.controller.domain.Recipe;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class RecipeUpdateRequest extends RecipeAddRequest {

    private Long id;

    public void mergeForPatch(Recipe existingRecipe) {
        if (existingRecipe.getId().equals(this.getId())) {
            if (this.getIngredients() != null && !this.getIngredients().isEmpty()) {
                existingRecipe.setIngredients(this.getIngredients());
            }
            if (this.getInstructions() != null && !this.getInstructions().trim().isEmpty()) {
                existingRecipe.setInstructions(this.getInstructions());
            }
            if (this.getNumberOfServings() != null && this.getNumberOfServings() > 0) {
                existingRecipe.setNumberOfServings(this.getNumberOfServings());
            }
            if (this.getVegetarian() != null) {
                existingRecipe.setVegetarian(this.getVegetarian());
            }
        }

    }
}
