package dev.danielstephenson.arbor.recipes;

import dev.danielstephenson.arbor.api.RecipeSpec;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The catalog: every recipe is a valid game recipe, names are unique, switches and text work. */
public final class CatalogTest {
    static int failures;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "ok   " : "FAIL ") + what);
        if (!ok) {
            failures++;
        }
    }

    public static void main(String[] args) {
        check(Catalog.ALL.size() == 14, "14 recipes");
        Set<String> keys = new HashSet<>();
        Set<String> results = new HashSet<>();
        for (Recipe r : Catalog.ALL) {
            check(keys.add(r.key()), "unique key " + r.key());
            check(results.add(r.result()), "one recipe per result " + r.result());
            boolean valid;
            try {
                RecipeSpec spec = r.spec(r.id());
                valid = spec.shaped() == r.isShaped() && spec.count() == r.count();
            } catch (RuntimeException e) {
                valid = false;
            }
            check(valid, r.key() + " is a valid game recipe (shape, keys, counts)");
            check(r.id().equals("recipes:" + r.key()), r.key() + " has the id recipes:" + r.key());
            check(!r.inputs().isEmpty() && r.inputs().values().stream().allMatch(n -> n > 0), r.key() + " costs something");
            check(r.inputs().keySet().stream().noneMatch(i -> i.startsWith("recipes:")),
                    r.key() + " uses vanilla ingredients only (a virtual item could not be one)");
        }
        // the plain game already crafts these, so they are not repeated
        for (String k : List.of("lead", "name_tag", "saddle", "slime_ball")) {
            check(Catalog.find(k).isEmpty(), k + " is left to the plain game");
        }
        check(Catalog.find(" Chainmail_Boots ").isPresent(), "names are found without case or blanks");
        check(Catalog.find("nothing").isEmpty() && Catalog.find(null).isEmpty(), "unknown names are refused");
        check(Catalog.find("chainmail_boots").get().inputs().get("minecraft:iron_nugget") == 4, "boots cost 4 nuggets");
        check(Catalog.find("gunpowder").get().inputs().get("minecraft:sand") == 2, "shapeless ingredients are counted");
        check(Catalog.find("cobweb").get().inputs().get("minecraft:string") == 5, "a cobweb costs 5 string");

        // settings: a lookup with defaults
        Settings s = new Settings((k, d) -> d);
        check(!s.virtualResults && s.unlock == Settings.Unlock.JOIN && Catalog.ALL.stream().allMatch(s::enabled), "defaults: all on, plain results, unlock on join");
        Settings off = new Settings((k, d) -> k.equals("recipe.cobweb.enabled") ? "false" : k.equals("unlock") ? " NONE " : k.equals("virtualResults") ? "true" : d);
        check(!off.enabled(Catalog.find("cobweb").get()) && off.enabled(Catalog.find("string").get()), "one recipe can be switched off");
        check(off.unlock == Settings.Unlock.NONE && off.virtualResults, "unlock none and marked results");
        Settings junk = new Settings((k, d) -> "banana");
        check(!junk.virtualResults && junk.unlock == Settings.Unlock.JOIN && junk.enabled(Catalog.ALL.get(0)), "bad values fall back to the defaults");
        Settings nul = new Settings((k, d) -> null);
        check(!nul.virtualResults && nul.enabled(Catalog.ALL.get(0)), "a missing value falls back to the default");

        // text
        check(Describe.itemName("minecraft:iron_nugget").equals("Iron Nugget"), "item names are readable");
        check(Describe.itemName("#minecraft:wool").equals("any Wool"), "tags read as 'any ...'");
        check(Describe.line(Catalog.find("gunpowder").get(), true).equals("gunpowder - Gunpowder x2: 1 any Coals, 1 Flint, 2 Sand"), "list line");
        check(Describe.line(Catalog.find("cobweb").get(), false).endsWith("(switched off)"), "a switched-off recipe says so");
        List<String> d = Describe.details(Catalog.find("chainmail_boots").get(), true);
        check(d.equals(List.of("Chainmail Boots - makes 1", "Shaped, place it like this in a crafting table (empty = nothing):",
                "[N][ ][N]", "[N][ ][N]", "N = Iron Nugget")), "pattern text for a vanilla client: " + d);
        check(Describe.details(Catalog.find("string").get(), true).get(1).equals("Shapeless, any order in a crafting table: 1 any Wool"), "shapeless text");
        check(Describe.cleanWord("a§cb\n").equals("acb") && Describe.cleanWord("x".repeat(99)).length() == 40, "typed words are cleaned and capped");
        if (failures > 0) {
            System.out.println(failures + " failed");
            System.exit(1);
        }
    }
}
