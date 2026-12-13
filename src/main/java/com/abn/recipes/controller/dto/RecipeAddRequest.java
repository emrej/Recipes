package com.abn.recipes.controller.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor
@Getter
@Setter
public class RecipeAddRequest {

    private List<String> ingredients;
    private String instructions;
    private Integer numberOfServings;
    private Boolean vegetarian;

}
