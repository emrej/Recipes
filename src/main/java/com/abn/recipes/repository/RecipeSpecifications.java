package com.abn.recipes.repository;

import com.abn.recipes.domain.Recipe;
import com.abn.recipes.domain.Recipe_;
import jakarta.persistence.criteria.ListJoin;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RecipeSpecifications {

    private static final char ESCAPE_CHARACTER = '\\';

    private RecipeSpecifications() {
    }

    public static Specification<Recipe> search(List<String> inclusiveIngredients,
                                               List<String> exclusiveIngredients,
                                               String instructions,
                                               Integer numberOfServings,
                                               Boolean vegetarian) {
        List<Specification<Recipe>> specifications = new ArrayList<>();

        if (inclusiveIngredients != null) {
            for (String ingredient : inclusiveIngredients) {
                if (ingredient == null || ingredient.isBlank()) {
                    continue;
                }
                specifications.add(containsIngredient(ingredient));
            }
        }
        if (exclusiveIngredients != null) {
            for (String ingredient : exclusiveIngredients) {
                if (ingredient == null || ingredient.isBlank()) {
                    continue;
                }
                specifications.add(Specification.not(containsIngredient(ingredient)));
            }
        }
        if (instructions != null && !instructions.isBlank()) {
            specifications.add(instructionsContain(instructions));
        }
        if (numberOfServings != null && numberOfServings > 0) {
            specifications.add(servesAtLeast(numberOfServings));
        }
        if (vegetarian != null) {
            specifications.add(isVegetarian(vegetarian));
        }

        return Specification.allOf(specifications);
    }

    public static Specification<Recipe> containsIngredient(String ingredient) {
        String matchedIngredient = ingredient.toLowerCase(Locale.ROOT);
        return (root, query, criteriaBuilder) -> {
            Subquery<Long> matchingIngredient = query.subquery(Long.class);
            Root<Recipe> recipeWithIngredient = matchingIngredient.from(Recipe.class);
            ListJoin<Recipe, String> storedIngredient = recipeWithIngredient.join(Recipe_.ingredients);
            matchingIngredient.select(recipeWithIngredient.get(Recipe_.id));
            matchingIngredient.where(
                    criteriaBuilder.equal(recipeWithIngredient.get(Recipe_.id), root.get(Recipe_.id)),
                    criteriaBuilder.equal(criteriaBuilder.lower(storedIngredient), matchedIngredient)
            );
            return criteriaBuilder.exists(matchingIngredient);
        };
    }

    public static Specification<Recipe> instructionsContain(String instructions) {
        String pattern = containsPattern(instructions);
        return (root, _, criteriaBuilder) -> criteriaBuilder.like(
                criteriaBuilder.lower(root.get(Recipe_.instructions)),
                pattern,
                ESCAPE_CHARACTER
        );
    }

    public static Specification<Recipe> servesAtLeast(Integer numberOfServings) {
        return (root, _, criteriaBuilder) ->
                criteriaBuilder.greaterThanOrEqualTo(root.get(Recipe_.numberOfServings), numberOfServings);
    }

    public static Specification<Recipe> isVegetarian(Boolean vegetarian) {
        return (root, _, criteriaBuilder) -> criteriaBuilder.equal(root.get(Recipe_.vegetarian), vegetarian);
    }

    private static String containsPattern(String value) {
        String escaped = value.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
