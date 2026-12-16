package dev.danielstephenson.arbor.recipes;

import dev.danielstephenson.arbor.api.ArborMod;
import dev.danielstephenson.arbor.api.ArgType;
import dev.danielstephenson.arbor.api.CommandSender;
import dev.danielstephenson.arbor.api.ItemHandle;
import dev.danielstephenson.arbor.api.ItemSpec;
import dev.danielstephenson.arbor.api.ModContext;
import dev.danielstephenson.arbor.api.ModLogger;
import dev.danielstephenson.arbor.api.Player;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * More crafting recipes for items the plain game cannot craft (a port of the More-Recipes plugin). Everything is
 * added with the game's own recipe system, so vanilla clients craft, see and unlock the recipes without any mod.
 * Nothing is stored: the mod keeps no player data.
 */
public final class Recipes implements ArborMod {
    static final String ID = "recipes";
    private static final int MAX_GIVE = 64;

    private ModLogger log;
    private ModContext ctx;
    private Settings settings;
    private final List<Recipe> active = new ArrayList<>();
    private final Map<String, ItemHandle> handles = new HashMap<>();

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String name() {
        return "Recipes";
    }

    @Override
    public void onLoad(ModContext context) {
        this.ctx = context;
        this.log = context.logger();
        this.settings = new Settings(context.config()::get);

        List<Recipe> wanted = new ArrayList<>();
        for (Recipe r : Catalog.ALL) {
            if (settings.enabled(r)) {
                wanted.add(r);
            }
        }
        // a recipe that could be used in a loop that makes material is never added (the catalog passes this; it guards edits)
        List<String> problems = Loops.problems(wanted, Loops.VANILLA, Loops.VALUE);
        if (!problems.isEmpty()) {
            log.warn("recipes refused, they could make material in a loop: " + problems);
            return;
        }
        for (Recipe r : wanted) {
            try {
                String result = r.result();
                if (settings.virtualResults) {
                    ItemHandle h = context.content().item(r.id(), ItemSpec.stand(r.result()));
                    handles.put(r.key(), h);
                    result = r.id();
                }
                context.content().recipe(r.id(), r.spec(result));
                active.add(r);
            } catch (RuntimeException e) {
                log.warn("recipe " + r.key() + " not added: " + e.getMessage());
            }
        }
        context.events().onPlayerJoin(this::onJoin);
        registerCommands();
        log.info("loaded: /recipes, " + active.size() + " of " + Catalog.ALL.size() + " recipes added (results "
                + (settings.virtualResults ? "marked as items of this mod" : "plain vanilla items") + ", game " + context.gameVersion() + ")");
    }

    private String[] ids() {
        return active.stream().map(Recipe::id).toArray(String[]::new);
    }

    private void onJoin(Player p) {
        if (settings.unlock == Settings.Unlock.JOIN && !active.isEmpty()) {
            try {
                int n = p.awardRecipes(ids());
                if (n > 0) {
                    log.info(p.name() + " learned " + n + " recipe(s)");
                }
            } catch (RuntimeException e) {
                log.warn("could not unlock recipes for " + p.name() + ": " + e.getMessage());
            }
        }
    }

    private void registerCommands() {
        ctx.commands().command("recipes")
                .literal("list", c -> c.executes(this::list))
                .literal("info", c -> c.argument("recipe", ArgType.WORD).suggests((s, partial) -> Catalog.keys()).executes(this::info))
                .literal("unlock", c -> c.executes(this::unlock))
                .literal("help", c -> c.executes(this::help))
                .literal("give", c -> c.permission("recipes.admin", 2).argument("recipe", ArgType.WORD)
                        .suggests((s, partial) -> Catalog.keys()).optionalArgument("amount", ArgType.INTEGER).executes(this::give))
                .executes(this::list);
    }

    private void help(CommandSender s) {
        s.reply("Recipes: extra crafting recipes. Commands:");
        s.reply("/recipes list - every recipe and its cost");
        s.reply("/recipes info <name> - the pattern of one recipe");
        s.reply("/recipes unlock - add all of them to your recipe book");
        if (s.hasPermission("recipes.admin", 2)) {
            s.reply("/recipes give <name> [amount] - for operators: take the item directly (1 to " + MAX_GIVE + ")");
        }
    }

    private void list(CommandSender s) {
        s.reply("Extra recipes (" + Catalog.ALL.size() + "), /recipes info <name> shows the pattern:");
        for (Recipe r : Catalog.ALL) {
            s.reply(Describe.line(r, active.contains(r)));
        }
    }

    private void info(CommandSender s) {
        String key = Describe.cleanWord(s.args().string("recipe"));
        Optional<Recipe> r = Catalog.find(key);
        if (r.isEmpty()) {
            s.reply("No recipe called " + key + ". /recipes list shows them all.");
            return;
        }
        for (String line : Describe.details(r.get(), active.contains(r.get()))) {
            s.reply(line);
        }
    }

    private void unlock(CommandSender s) {
        Optional<Player> p = s.player();
        if (p.isEmpty()) {
            s.reply("Only a player has a recipe book.");
            return;
        }
        int n = active.isEmpty() ? 0 : p.get().awardRecipes(ids());
        s.reply(n == 0 ? "Nothing new: you know every extra recipe." : "Added " + n + " recipe(s) to your recipe book.");
    }

    private void give(CommandSender s) {
        Optional<Player> p = s.player();
        if (p.isEmpty()) {
            s.reply("Only a player can take items.");
            return;
        }
        String key = Describe.cleanWord(s.args().string("recipe"));
        Optional<Recipe> r = Catalog.find(key);
        if (r.isEmpty() || !active.contains(r.get())) {
            s.reply("No active recipe called " + key + ".");
            return;
        }
        int amount = s.args().has("amount") ? s.args().integer("amount") : 1;
        if (amount < 1 || amount > MAX_GIVE) {
            s.reply("The amount must be between 1 and " + MAX_GIVE + ".");
            return;
        }
        ItemHandle h = handles.get(r.get().key());
        if (h != null) {
            h.give(p.get(), amount);
        } else {
            p.get().give(r.get().result(), amount);
        }
        s.reply("Gave " + amount + " " + Describe.name(r.get()) + ".");
    }
}
