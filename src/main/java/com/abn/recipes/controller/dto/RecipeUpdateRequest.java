package com.abn.recipes.controller.dto;

import com.abn.recipes.controller.domain.Recipe;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor
@Getter
@Setter
public class RecipeUpdateRequest {

    @NotNull(message = "is required")
    private Long id;

    @Size(min = 1, message = "at least one ingredient is required")
    private List<@NotBlank(message = "must not be blank") @Size(min = 3, message = "must be at least 3 characters") String> ingredients;

    @Size(min = 3, max = 1000, message = "must be between 3 and 1000 characters")
    @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")
    private String instructions;

    @Positive(message = "must be greater than zero")
    private Integer numberOfServings;

    private Boolean vegetarian;

    public void mergeForPatch(Recipe existingRecipe) {
        if (existingRecipe.getId().equals(this.getId())) {
            if (this.getIngredients() != null) {
                existingRecipe.setIngredients(this.getIngredients());
            }
            if (this.getInstructions() != null) {
                existingRecipe.setInstructions(this.getInstructions());
            }
            if (this.getNumberOfServings() != null) {
                existingRecipe.setNumberOfServings(this.getNumberOfServings());
            }
            if (this.getVegetarian() != null) {
                existingRecipe.setVegetarian(this.getVegetarian());
            }
        }

    }
}
