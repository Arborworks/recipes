package dev.danielstephenson.arbor.recipes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Text for the chat replies (no game types, so it can be tested): vanilla clients read recipes from these lines. */
final class Describe {
    private Describe() { }

    /** {@code minecraft:iron_nugget} to "Iron Nugget"; a tag {@code #minecraft:wool} to "any Wool". */
    static String itemName(String id) {
        boolean tag = id.startsWith("#");
        String path = id.substring(id.indexOf(':') + 1).replace('/', ' ').replace('_', ' ');
        StringBuilder sb = new StringBuilder();
        for (String w : path.split(" +")) {
            if (!w.isEmpty()) {
                sb.append(sb.length() == 0 ? "" : " ").append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return tag ? "any " + sb : sb.toString();
    }

    static String name(Recipe r) {
        return itemName(r.result());
    }

    /** One line of {@code /recipes list}: {@code chainmail_boots - Chainmail Boots: 4 Iron Nugget}. */
    static String line(Recipe r, boolean enabled) {
        return r.key() + " - " + name(r) + (r.count() > 1 ? " x" + r.count() : "") + ": " + cost(r) + (enabled ? "" : " (switched off)");
    }

    static String cost(Recipe r) {
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Integer> e : r.inputs().entrySet()) {
            parts.add(e.getValue() + " " + itemName(e.getKey()));
        }
        return String.join(", ", parts);
    }

    /** The lines of {@code /recipes info <name>}: the grid for a shaped recipe, the list for a shapeless one. */
    static List<String> details(Recipe r, boolean enabled) {
        List<String> out = new ArrayList<>();
        out.add(name(r) + " - makes " + r.count() + (enabled ? "" : " (switched off)"));
        if (r.isShaped()) {
            out.add("Shaped, place it like this in a crafting table (empty = nothing):");
            for (String row : r.pattern()) {
                StringBuilder sb = new StringBuilder();
                for (char ch : row.toCharArray()) {
                    sb.append(ch == ' ' ? "[ ]" : "[" + ch + "]");
                }
                out.add(sb.toString());
            }
            Map<Character, String> legend = new TreeMap<>(r.keys());
            List<String> parts = new ArrayList<>();
            for (Map.Entry<Character, String> e : legend.entrySet()) {
                parts.add(e.getKey() + " = " + itemName(e.getValue()));
            }
            out.add(String.join(", ", parts));
        } else {
            out.add("Shapeless, any order in a crafting table: " + cost(r));
        }
        return out;
    }

    /** A word typed by a player: control characters and section signs removed, at most 40 characters. */
    static String cleanWord(String text) {
        String t = text == null ? "" : text.replaceAll("[\\p{Cntrl}\\u00a7]", "").strip();
        return t.length() > 40 ? t.substring(0, 40) : t;
    }
}
