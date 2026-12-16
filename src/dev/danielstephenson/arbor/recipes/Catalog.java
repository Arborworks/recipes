package dev.danielstephenson.arbor.recipes;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The recipes this mod adds. Items the plain game 26.3 already crafts (lead, name tag, saddle, slime ball) are not
 * repeated. The shapes are new work, chosen so that no recipe pays back its own cost (see {@link Loops}).
 */
final class Catalog {
    private Catalog() { }

    static final List<Recipe> ALL = List.of(
            Recipe.shaped("blaze_rod", "minecraft:blaze_rod", 1, List.of("G", "M", "G"),
                    Map.of('G', "minecraft:gold_ingot", 'M', "minecraft:magma_cream")),
            Recipe.shaped("chainmail_helmet", "minecraft:chainmail_helmet", 1, List.of("NNN", "N N"),
                    Map.of('N', "minecraft:iron_nugget")),
            Recipe.shaped("chainmail_chestplate", "minecraft:chainmail_chestplate", 1, List.of("N N", "NNN", "NNN"),
                    Map.of('N', "minecraft:iron_nugget")),
            Recipe.shaped("chainmail_leggings", "minecraft:chainmail_leggings", 1, List.of("NNN", "N N", "N N"),
                    Map.of('N', "minecraft:iron_nugget")),
            Recipe.shaped("chainmail_boots", "minecraft:chainmail_boots", 1, List.of("N N", "N N"),
                    Map.of('N', "minecraft:iron_nugget")),
            Recipe.shaped("cobweb", "minecraft:cobweb", 1, List.of("S S", " S ", "S S"),
                    Map.of('S', "minecraft:string")),
            Recipe.shaped("diamond_horse_armor", "minecraft:diamond_horse_armor", 1, List.of("  D", "DWD", "DDD"),
                    Map.of('D', "minecraft:diamond", 'W', "#minecraft:wool")),
            Recipe.shaped("golden_horse_armor", "minecraft:golden_horse_armor", 1, List.of("  G", "GWG", "GGG"),
                    Map.of('G', "minecraft:gold_ingot", 'W', "#minecraft:wool")),
            Recipe.shaped("iron_horse_armor", "minecraft:iron_horse_armor", 1, List.of("  I", "IWI", "III"),
                    Map.of('I', "minecraft:iron_ingot", 'W', "#minecraft:wool")),
            Recipe.shaped("grass_block", "minecraft:grass_block", 1, List.of("G", "D"),
                    Map.of('G', "minecraft:short_grass", 'D', "minecraft:dirt")),
            Recipe.shapeless("gunpowder", "minecraft:gunpowder", 2,
                    "#minecraft:coals", "minecraft:flint", "minecraft:sand", "minecraft:sand"),
            Recipe.shapeless("prismarine_shard", "minecraft:prismarine_shard", 2, "minecraft:prismarine"),
            Recipe.shapeless("string", "minecraft:string", 2, "#minecraft:wool"),
            Recipe.shaped("totem_of_undying", "minecraft:totem_of_undying", 1, List.of("GEG", "EDE", " G "),
                    Map.of('G', "minecraft:gold_ingot", 'E', "minecraft:emerald", 'D', "minecraft:diamond")));

    static Optional<Recipe> find(String key) {
        String k = key == null ? "" : key.strip().toLowerCase(java.util.Locale.ROOT);
        return ALL.stream().filter(r -> r.key().equals(k)).findFirst();
    }

    static List<String> keys() {
        return ALL.stream().map(Recipe::key).toList();
    }
}
