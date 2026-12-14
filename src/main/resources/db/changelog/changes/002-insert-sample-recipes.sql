-- liquibase formatted sql

-- changeset recipes:002-insert-sample-recipes context:"dev or test"
-- Do not delete or edit the changeset line above. Add a new changeset instead.
INSERT INTO recipe (id, instructions, number_of_servings, vegetarian) VALUES
(1, 'Cook the spaghetti until al dente. Saute garlic in olive oil, add cherry tomatoes and basil, then toss with the pasta.', 4, TRUE),
(2, 'Marinate the chicken in yogurt, garlic, ginger, and garam masala. Bake until cooked through and lightly charred.', 4, FALSE),
(3, 'Chop the cucumber and tomato. Add olives and feta, then dress with olive oil.', 2, TRUE),
(4, 'Brown the beef. Add onion, carrot, potato, and beef stock, then simmer until the meat is tender.', 6, FALSE),
(5, 'Saute onion and mushrooms. Stir in arborio rice and add vegetable stock a ladle at a time until creamy. Finish with parmesan.', 3, TRUE);

INSERT INTO recipe_ingredient (recipe_id, ingredient_order, ingredient) VALUES
(1, 0, 'spaghetti'),
(1, 1, 'cherry tomatoes'),
(1, 2, 'garlic'),
(1, 3, 'basil'),
(1, 4, 'olive oil'),
(2, 0, 'chicken breast'),
(2, 1, 'yogurt'),
(2, 2, 'garam masala'),
(2, 3, 'garlic'),
(2, 4, 'ginger'),
(3, 0, 'cucumber'),
(3, 1, 'tomato'),
(3, 2, 'feta'),
(3, 3, 'olives'),
(3, 4, 'olive oil'),
(4, 0, 'beef'),
(4, 1, 'potato'),
(4, 2, 'carrot'),
(4, 3, 'onion'),
(4, 4, 'beef stock'),
(5, 0, 'arborio rice'),
(5, 1, 'mushrooms'),
(5, 2, 'onion'),
(5, 3, 'vegetable stock'),
(5, 4, 'parmesan');

ALTER TABLE recipe ALTER COLUMN id RESTART WITH 6;
