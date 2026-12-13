package com.abn.recipes.repository;

import com.abn.recipes.domain.Recipe;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecipeRepository extends JpaRepository<Recipe, Long>, JpaSpecificationExecutor<Recipe> {

    default Page<Recipe> searchRecipe(List<String> inclusiveIngredients,
                                      List<String> exclusiveIngredients,
                                      String instructions,
                                      Integer numberOfServings,
                                      Boolean vegetarian,
                                      Pageable pageable) {
        return findAll(RecipeSpecifications.search(
                inclusiveIngredients,
                exclusiveIngredients,
                instructions,
                numberOfServings,
                vegetarian
        ), pageable);
    }
}
