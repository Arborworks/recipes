package dev.danielstephenson.arbor.recipes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Proves that no recipe can be used in a loop that makes material: craft something, turn it back into its
 * ingredients with a recipe, furnace or crafting table of the plain game, and end up with at least what was put in.
 *
 * <p>The method is a potential function. Every item that can be part of such a loop has a value ({@link #VALUE}).
 * A recipe of this mod must be strictly worth less in its result than in its ingredients, and every conversion of the
 * plain game that can feed on a result ({@link #VANILLA}) must not make value. Then each step of any loop loses value
 * or keeps it, and a loop that starts and ends with the same items would need a step that gains: there is none.
 * A result that nothing converts further (a "sink") needs no value at all, because no loop can leave it.
 * Ingredients are only ever vanilla items: a virtual item cannot be an ingredient (the game matches by item).
 */
final class Loops {
    private Loops() { }

    /** A conversion of the plain game: {@code in} turns into {@code out} (furnace, blast furnace or crafting). */
    record Conversion(String what, Map<String, Integer> in, Map<String, Integer> out) { }

    /**
     * Found by scanning every recipe of the 26.3 server jar (see docs/loop-scan.md): all that take a result or an
     * ingredient of this mod and make something that is itself an ingredient or a result of it.
     */
    static final List<Conversion> VANILLA = List.of(
            c("chainmail helmet smelted", "minecraft:chainmail_helmet", 1, "minecraft:iron_nugget", 1),
            c("chainmail chestplate smelted", "minecraft:chainmail_chestplate", 1, "minecraft:iron_nugget", 1),
            c("chainmail leggings smelted", "minecraft:chainmail_leggings", 1, "minecraft:iron_nugget", 1),
            c("chainmail boots smelted", "minecraft:chainmail_boots", 1, "minecraft:iron_nugget", 1),
            c("iron horse armor smelted", "minecraft:iron_horse_armor", 1, "minecraft:iron_nugget", 1),
            c("golden horse armor smelted", "minecraft:golden_horse_armor", 1, "minecraft:gold_nugget", 1),
            c("iron ingot to nuggets", "minecraft:iron_ingot", 1, "minecraft:iron_nugget", 9),
            c("iron nuggets to ingot", "minecraft:iron_nugget", 9, "minecraft:iron_ingot", 1),
            c("gold ingot to nuggets", "minecraft:gold_ingot", 1, "minecraft:gold_nugget", 9),
            c("gold nuggets to ingot", "minecraft:gold_nugget", 9, "minecraft:gold_ingot", 1),
            c("string to wool", "minecraft:string", 4, "#minecraft:wool", 1),
            c("shards to prismarine", "minecraft:prismarine_shard", 4, "minecraft:prismarine", 1));

    /** The potential: what an item is worth. Whole numbers, no unit (1 = a nugget or a piece of string). */
    static final Map<String, Integer> VALUE = values();

    private static Conversion c(String what, String in, int inCount, String out, int outCount) {
        return new Conversion(what, Map.of(in, inCount), Map.of(out, outCount));
    }

    private static Map<String, Integer> values() {
        Map<String, Integer> v = new LinkedHashMap<>();
        v.put("minecraft:string", 1);
        v.put("#minecraft:wool", 4);
        v.put("minecraft:cobweb", 4);
        v.put("minecraft:iron_nugget", 1);
        v.put("minecraft:iron_ingot", 9);
        v.put("minecraft:gold_nugget", 1);
        v.put("minecraft:gold_ingot", 9);
        v.put("minecraft:prismarine_shard", 1);
        v.put("minecraft:prismarine", 4);
        v.put("minecraft:chainmail_helmet", 4);
        v.put("minecraft:chainmail_chestplate", 7);
        v.put("minecraft:chainmail_leggings", 6);
        v.put("minecraft:chainmail_boots", 3);
        v.put("minecraft:iron_horse_armor", 40);
        v.put("minecraft:golden_horse_armor", 40);
        return Map.copyOf(v);
    }

    /** Problems found for the recipes (empty when no loop can make material). One text per problem. */
    static List<String> problems(List<Recipe> recipes, List<Conversion> conversions, Map<String, Integer> value) {
        List<String> out = new ArrayList<>();
        for (Conversion c : conversions) {
            Long in = total(c.in(), value), made = total(c.out(), value);
            if (in == null || made == null) {
                out.add(c.what() + ": an item has no value");
            } else if (made > in) {
                out.add(c.what() + ": the plain game makes value (" + in + " in, " + made + " out)");
            }
        }
        for (Recipe r : recipes) {
            if (r.inputs().containsKey(r.result())) {
                out.add(r.key() + ": the result is its own ingredient");
            }
            if (isSink(r, recipes, conversions)) {
                continue;
            }
            Long in = total(r.inputs(), value);
            Long made = total(Map.of(r.result(), r.count()), value);
            if (in == null || made == null) {
                out.add(r.key() + ": its result goes on to other recipes but an item has no value");
            } else if (made >= in) {
                out.add(r.key() + ": worth " + made + " when crafted from " + in + ": a loop could make material");
            }
        }
        return out;
    }

    /** True when nothing consumes the result: no other recipe of the mod, no conversion of the plain game. */
    static boolean isSink(Recipe r, List<Recipe> recipes, List<Conversion> conversions) {
        for (Recipe other : recipes) {
            if (other.inputs().containsKey(r.result())) {
                return false;
            }
        }
        for (Conversion c : conversions) {
            if (c.in().containsKey(r.result())) {
                return false;
            }
        }
        return true;
    }

    /** The sum of value times count, or null when an item has no value. */
    private static Long total(Map<String, Integer> items, Map<String, Integer> value) {
        long sum = 0;
        for (Map.Entry<String, Integer> e : items.entrySet()) {
            Integer v = value.get(e.getKey());
            if (v == null) {
                return null;
            }
            sum += (long) v * e.getValue();
        }
        return sum;
    }
}
