package com.abn.recipes.repository;

import com.abn.recipes.domain.Recipe;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Make sure n+1 query problem does not exist
 */
@SpringBootTest
class RecipeRepositoryQueryCountTest {

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    @Transactional
    void searchLoadsEveryRecipeWithItsIngredientsInOneStatement() {
        Statistics statistics = statistics();

        Page<Recipe> recipes = recipeRepository.searchRecipe(null, null, null, null, null, Pageable.unpaged());
        List<Integer> ingredientCounts = recipes.getContent().stream()
                .map(recipe -> recipe.getIngredients().size())
                .toList();

        assertEquals(
                List.of("spaghetti", "cherry tomatoes", "garlic", "basil", "olive oil"),
                recipes.getContent().getFirst().getIngredients()
        );
        assertEquals(List.of(5, 5, 5, 5, 5), ingredientCounts);
        assertEquals(1, statistics.getPrepareStatementCount());
    }

    @Test
    @Transactional
    void findByIdLoadsTheRecipeWithItsIngredientsInOneStatement() {
        Statistics statistics = statistics();

        Recipe recipe = recipeRepository.findById(1L).orElseThrow();

        assertEquals(5, recipe.getIngredients().size());
        assertEquals(1, statistics.getPrepareStatementCount());
    }

    private Statistics statistics() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        return statistics;
    }
}
