package com.abn.recipes.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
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
    private Long id;

    @Version
    @Column(nullable = false)
    private Long version;

    @ElementCollection
    @CollectionTable(
            name = "recipe_ingredient",
            joinColumns = @JoinColumn(name = "recipe_id", nullable = false),
            indexes = @Index(name = "idx_recipe_ingredient_ingredient", columnList = "ingredient")
    )
    @OrderColumn(name = "ingredient_order", nullable = false)
    @Column(name = "ingredient", nullable = false, length = 1000)
    private List<String> ingredients;

    @Column(nullable = false, length = 1000)
    private String instructions;

    @Column(nullable = false)
    private Integer numberOfServings;

    @Column(nullable = false)
    private Boolean vegetarian;

    @CreationTimestamp
    @Column(name = "created_date", nullable = false, updatable = false)
    private Instant createdDate;

    @UpdateTimestamp
    @Column(name = "last_modified_date", nullable = false)
    private Instant lastModifiedDate;

}
