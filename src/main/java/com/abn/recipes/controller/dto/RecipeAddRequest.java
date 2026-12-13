package com.abn.recipes.controller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor
@Getter
@Setter
public class RecipeAddRequest {

    @NotEmpty(message = "at least one ingredient is required")
    private List<@NotBlank(message = "must not be blank") @Size(min = 3, message = "must be at least 3 characters") String> ingredients;

    @NotBlank(message = "must not be blank")
    @Size(min = 3, max = 1000, message = "must be between 3 and 1000 characters")
    private String instructions;

    @NotNull(message = "is required")
    @Positive(message = "must be greater than zero")
    private Integer numberOfServings;

    @NotNull(message = "is required")
    private Boolean vegetarian;

}
