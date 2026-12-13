package com.abn.recipes.controller.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(
        name = "recipe",
        indexes = {
                @Index(name = "idx_recipe_vegetarian", columnList = "vegetarian"),
                @Index(name = "idx_recipe_number_of_servings", columnList = "number_of_servings"),
                @Index(name = "idx_recipe_instructions", columnList = "instructions")
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Recipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ElementCollection
    @CollectionTable(
            name = "recipe_ingredient",
            joinColumns = @JoinColumn(name = "recipe_id", nullable = false),
            indexes = @Index(name = "idx_recipe_ingredient_ingredient", columnList = "ingredient")
    )
    @OrderColumn(name = "ingredient_order", nullable = false)
    @Column(name = "ingredient", nullable = false, length = 1000)
    List<String> ingredients;

    @Column(nullable = false, length = 1000)
    String instructions;

    @Column(nullable = false)
    Integer numberOfServings;

    @Column(nullable = false)
    Boolean vegetarian;

}
