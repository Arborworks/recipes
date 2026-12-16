package dev.danielstephenson.arbor.recipes;

import java.util.Locale;
import java.util.function.BiFunction;

/** Config values, read through a lookup {@code (key, default) -> text} so tests need no game. Bad values fall back to the default. */
final class Settings {
    /** When recipes are added to a player's recipe book. */
    enum Unlock { JOIN, NONE }

    final boolean virtualResults;
    final Unlock unlock;
    private final BiFunction<String, String, String> get;

    Settings(BiFunction<String, String, String> get) {
        this.get = get;
        virtualResults = bool("virtualResults", false);
        String u = text("unlock", "join").strip().toLowerCase(Locale.ROOT);
        unlock = u.equals("none") ? Unlock.NONE : Unlock.JOIN;
    }

    /** Whether the recipe is switched on ({@code recipe.<key>.enabled}, default true). */
    boolean enabled(Recipe r) {
        return bool("recipe." + r.key() + ".enabled", true);
    }

    private boolean bool(String key, boolean def) {
        String t = text(key, Boolean.toString(def)).strip().toLowerCase(Locale.ROOT);
        if (t.equals("true")) {
            return true;
        }
        return t.equals("false") ? false : def;
    }

    private String text(String key, String def) {
        String v = get.apply(key, def);
        return v == null ? def : v;
    }
}
