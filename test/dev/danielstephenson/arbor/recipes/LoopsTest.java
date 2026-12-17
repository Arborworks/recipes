package dev.danielstephenson.arbor.recipes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The anti-duplication checks: no recipe can be used in a loop (craft, convert back, repeat) that makes material. */
public final class LoopsTest {
    static int failures;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "ok   " : "FAIL ") + what);
        if (!ok) {
            failures++;
        }
    }

    public static void main(String[] args) {
        List<String> all = Loops.problems(Catalog.ALL, Loops.VANILLA, Loops.VALUE);
        check(all.isEmpty(), "the whole catalog passes the loop check" + (all.isEmpty() ? "" : ": " + all));

        // each recipe on its own, with the reason it cannot be a loop
        for (Recipe r : Catalog.ALL) {
            List<String> p = Loops.problems(List.of(r), Loops.VANILLA, Loops.VALUE);
            String why;
            if (Loops.isSink(r, Catalog.ALL, Loops.VANILLA)) {
                why = "nothing turns the result back into anything, so no loop can start from it";
            } else {
                why = "the result is worth less than the ingredients (" + worth(r.inputs()) + " in, "
                        + worth(Map.of(r.result(), r.count())) + " out) and every way back loses or keeps value";
            }
            check(p.isEmpty(), "no gain loop: " + r.key() + " (" + why + ")");
            check(!r.inputs().containsKey(r.result()), "no self loop: " + r.key() + " does not use its own result");
        }

        // the ways back that the plain game has, as they are in the table
        check(Loops.VANILLA.stream().noneMatch(c -> value(c.out()) > value(c.in())), "no conversion of the plain game in the table makes value");

        // negative tests: the checker must catch loops, or the checks above prove nothing
        Recipe greedyString = Recipe.shapeless("greedy_string", "minecraft:string", 5, "#minecraft:wool");
        check(!Loops.problems(List.of(greedyString), Loops.VANILLA, Loops.VALUE).isEmpty(),
                "caught: 1 wool to 5 string (4 string make a wool, so a loop would gain)");
        Recipe even = Recipe.shapeless("even_string", "minecraft:string", 4, "#minecraft:wool");
        check(!Loops.problems(List.of(even), Loops.VANILLA, Loops.VALUE).isEmpty(),
                "caught: 1 wool to 4 string (a loop of 4 string to wool and back would keep everything)");
        Recipe cheapMail = Recipe.shapeless("cheap_mail", "minecraft:chainmail_boots", 1, "minecraft:iron_nugget");
        check(!Loops.problems(List.of(cheapMail), Loops.VANILLA, Loops.VALUE).isEmpty(),
                "caught: chainmail boots from one nugget (smelting gives a nugget back)");
        Recipe rich = Recipe.shapeless("rich_shards", "minecraft:prismarine_shard", 5, "minecraft:prismarine");
        check(!Loops.problems(List.of(rich), Loops.VANILLA, Loops.VALUE).isEmpty(), "caught: 1 prismarine to 5 shards (4 shards make one)");
        Recipe selfLoop = Recipe.shapeless("self", "minecraft:string", 1, "minecraft:string");
        check(!Loops.problems(List.of(selfLoop), Loops.VANILLA, Loops.VALUE).isEmpty(), "caught: a recipe that uses its own result");
        List<Loops.Conversion> bad = new ArrayList<>(Loops.VANILLA);
        bad.add(new Loops.Conversion("nugget to ingot", Map.of("minecraft:iron_nugget", 1), Map.of("minecraft:iron_ingot", 1)));
        check(!Loops.problems(Catalog.ALL, bad, Loops.VALUE).isEmpty(), "caught: a conversion of the plain game that makes value");
        List<Loops.Conversion> unvalued = new ArrayList<>(Loops.VANILLA);
        unvalued.add(new Loops.Conversion("mystery", Map.of("minecraft:cobweb", 1), Map.of("minecraft:glow_berries", 1)));
        check(!Loops.problems(Catalog.ALL, unvalued, Loops.VALUE).isEmpty(), "caught: a way back through an item that has no value");

        // the one loop that exists is a losing one: 4 string -> wool -> 2 string -> ... cannot grow
        long string = 4;
        for (int i = 0; i < 100; i++) {
            long wool = string / 4;
            string = string % 4 + wool * 2;
        }
        check(string < 4, "starting with 4 string, wool and back 100 times ends with less than 4 (" + string + ")");
        // 5 string -> 1 cobweb, and nothing breaks a cobweb back into string
        check(Catalog.ALL.stream().noneMatch(r -> r.inputs().containsKey("minecraft:cobweb")), "nothing uses a cobweb as an ingredient");
        if (failures > 0) {
            System.out.println(failures + " failed");
            System.exit(1);
        }
    }

    static long value(Map<String, Integer> items) {
        long sum = 0;
        for (Map.Entry<String, Integer> e : items.entrySet()) {
            sum += (long) Loops.VALUE.getOrDefault(e.getKey(), 0) * e.getValue();
        }
        return sum;
    }

    static String worth(Map<String, Integer> items) {
        for (String k : items.keySet()) {
            if (!Loops.VALUE.containsKey(k)) {
                return "unpriced";
            }
        }
        return Long.toString(value(items));
    }
}
