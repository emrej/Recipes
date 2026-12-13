package com.abn.recipes.controller.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor
@Getter
@Setter
public class RecipeSearchRequest {

    private List<String> ingredients;
    private String instructionSearchText;
    private Integer numberOfServings;
    private Boolean vegetarian;

}
