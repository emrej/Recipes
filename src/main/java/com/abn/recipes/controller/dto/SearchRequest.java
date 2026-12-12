package com.abn.recipes.controller.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor
@Getter
@Setter
public class SearchRequest {

    List<String> ingredients;
    String instructionSearchText;
    Integer numberOfServings;
    Boolean vegetarian;

}
