package com.abn.recipes.repository;

import com.abn.recipes.domain.Recipe;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class RecipeRepositoryLockTest {

    @Autowired
    private RecipeRepository recipeRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @Transactional
    void saveRejectsAStaleVersion() {
        Recipe recipe = recipeRepository.findById(1L).orElseThrow();
        jdbcTemplate.update("UPDATE recipe SET version = version + 1 WHERE id = 1");
        recipe.setInstructions("Toss the pasta with garlic and basil");

        ObjectOptimisticLockingFailureException failure = assertThrows(
                ObjectOptimisticLockingFailureException.class,
                () -> recipeRepository.saveAndFlush(recipe)
        );

        assertEquals(1L, failure.getIdentifier());
    }

    @Test
    @Transactional
    void deleteRejectsAStaleVersion() {
        Recipe recipe = recipeRepository.findById(1L).orElseThrow();
        jdbcTemplate.update("UPDATE recipe SET version = version + 1 WHERE id = 1");

        ObjectOptimisticLockingFailureException failure = assertThrows(ObjectOptimisticLockingFailureException.class, () -> {
            recipeRepository.delete(recipe);
            recipeRepository.flush();
        });

        assertEquals(1L, failure.getIdentifier());
    }
}
