package dev.danielstephenson.arbor.recipes;

import dev.danielstephenson.arbor.api.RecipeSpec;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One crafting recipe of this mod, as plain data: a short {@code key} (the name players type), a vanilla result and
 * either a shaped pattern or a shapeless ingredient list. Ingredients are vanilla item ids or {@code #tags}.
 */
record Recipe(String key, String result, int count, List<String> pattern, Map<Character, String> keys,
              List<String> loose) {
    Recipe {
        pattern = List.copyOf(pattern);
        keys = Map.copyOf(keys);
        loose = List.copyOf(loose);
    }

    static Recipe shaped(String key, String result, int count, List<String> pattern, Map<Character, String> keys) {
        return new Recipe(key, result, count, pattern, keys, List.of());
    }

    static Recipe shapeless(String key, String result, int count, String... ingredients) {
        return new Recipe(key, result, count, List.of(), Map.of(), List.of(ingredients));
    }

    boolean isShaped() {
        return !pattern.isEmpty();
    }

    /** The recipe id inside the game: {@code recipes:<key>}. */
    String id() {
        return Recipes.ID + ":" + key;
    }

    /** What is consumed: each ingredient with how many of it. */
    Map<String, Integer> inputs() {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (isShaped()) {
            for (String row : pattern) {
                for (char c : row.toCharArray()) {
                    if (c != ' ') {
                        out.merge(keys.get(c), 1, Integer::sum);
                    }
                }
            }
        } else {
            for (String i : loose) {
                out.merge(i, 1, Integer::sum);
            }
        }
        return out;
    }

    /** The game's recipe description with {@code resultId} as result (the virtual item's id, or the vanilla one). */
    RecipeSpec spec(String resultId) {
        RecipeSpec spec = isShaped()
                ? RecipeSpec.shaped(resultId, count, pattern.toArray(String[]::new))
                : RecipeSpec.shapeless(resultId, count, loose.toArray(String[]::new));
        if (isShaped()) {
            for (Map.Entry<Character, String> e : keys.entrySet()) {
                spec = spec.key(e.getKey(), e.getValue());
            }
        }
        return spec.checked();
    }
}
