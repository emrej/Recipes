package com.abn.recipes.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor
@Getter
@Setter
public class RecipeSearchRequest {

    private List<String> inclusiveIngredients;
    private List<String> exclusiveIngredients;
    private String instructionSearchText;
    private Integer numberOfServings;
    private Boolean vegetarian;

}
