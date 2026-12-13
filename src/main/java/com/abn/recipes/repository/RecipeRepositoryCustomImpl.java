package com.abn.recipes.repository;

import com.abn.recipes.domain.Recipe;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Repository
public class RecipeRepositoryCustomImpl implements RecipeRepositoryCustom {

    private final EntityManager entityManager;

    public RecipeRepositoryCustomImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Recipe> searchRecipe(List<String> inclusiveIngredients,
                                     List<String> exclusiveIngredients,
                                     String instructions,
                                     Integer numberOfServings,
                                     Boolean vegetarian) {
        CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Recipe> query = criteriaBuilder.createQuery(Recipe.class);
        Root<Recipe> recipe = query.from(Recipe.class);
        List<Predicate> predicates = new ArrayList<>();

        if (inclusiveIngredients != null) {
            for (String ingredient : inclusiveIngredients) {
                if (ingredient == null || ingredient.isBlank()) {
                    continue;
                }
                predicates.add(ingredientContainedIn(query, criteriaBuilder, recipe, ingredient));
            }
        }
        if (exclusiveIngredients != null) {
            for (String ingredient : exclusiveIngredients) {
                if (ingredient == null || ingredient.isBlank()) {
                    continue;
                }
                predicates.add(criteriaBuilder.not(ingredientContainedIn(query, criteriaBuilder, recipe, ingredient)));
            }
        }
        if (instructions != null && !instructions.isBlank()) {
            predicates.add(criteriaBuilder.like(
                    criteriaBuilder.lower(recipe.get("instructions")),
                    containsPattern(instructions)
            ));
        }
        if (numberOfServings != null && numberOfServings > 0) {
            predicates.add(criteriaBuilder.greaterThanOrEqualTo(recipe.get("numberOfServings"), numberOfServings));
        }
        if (vegetarian != null) {
            predicates.add(criteriaBuilder.equal(recipe.get("vegetarian"), vegetarian));
        }

        query.select(recipe);
        if (!predicates.isEmpty()) {
            query.where(predicates.toArray(Predicate[]::new));
        }
        return entityManager.createQuery(query).getResultList();
    }

    private Predicate ingredientContainedIn(CriteriaQuery<Recipe> query,
                                            CriteriaBuilder criteriaBuilder,
                                            Root<Recipe> recipe,
                                            String ingredient) {
        Subquery<Long> matchingIngredient = query.subquery(Long.class);
        Root<Recipe> recipeWithIngredient = matchingIngredient.from(Recipe.class);
        Join<Recipe, String> storedIngredient = recipeWithIngredient.join("ingredients");
        matchingIngredient.select(recipeWithIngredient.get("id"));
        matchingIngredient.where(
                criteriaBuilder.equal(recipeWithIngredient.get("id"), recipe.get("id")),
                criteriaBuilder.equal(criteriaBuilder.lower(storedIngredient), ingredient.toLowerCase(Locale.ROOT))
        );
        return criteriaBuilder.exists(matchingIngredient);
    }

    private static String containsPattern(String value) {
        String escaped = value.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
