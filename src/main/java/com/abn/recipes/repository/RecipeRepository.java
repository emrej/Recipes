package com.abn.recipes.repository;

import com.abn.recipes.domain.Recipe;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RecipeRepository extends JpaRepository<Recipe, Long>, JpaSpecificationExecutor<Recipe> {

    @Override
    @EntityGraph(attributePaths = {"ingredients"})
    @NonNull Optional<Recipe> findById(@NonNull Long id);

    @Override
    @EntityGraph(attributePaths = {"ingredients"})
    @NonNull Page<Recipe> findAll(@NonNull Specification<Recipe> specification, @NonNull Pageable pageable);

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
