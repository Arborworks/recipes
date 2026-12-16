# Recipes

Extra crafting recipes for [Arbor](https://github.com/Arborworks/arbor) (Minecraft 26.3): items that the plain game cannot
craft. A port of the [More-Recipes](https://github.com/Dans-Plugins/More-Recipes) plugin by Dan's Plugins, written from its
documentation (no plugin code was used). Players need no client mod: the recipes are in the game's own recipe system, so
vanilla clients see them in the recipe book and craft them in any crafting table or crafter. Requires Arbor 0.8.0.

## Install

Put `recipes.jar` into the server's `mods/` folder and restart. Config (optional): `config/recipes.properties`.
The mod stores no data.

## Recipes

Shapes are shown with `/recipes info <name>`. Costs:

| Name | Makes | Cost |
| --- | --- | --- |
| `blaze_rod` | 1 blaze rod | 2 gold ingots, 1 magma cream |
| `chainmail_helmet` / `_chestplate` / `_leggings` / `_boots` | the armor piece | 5 / 8 / 7 / 4 iron nuggets (leather armor shapes) |
| `cobweb` | 1 cobweb | 5 string |
| `diamond_horse_armor` | 1 | 6 diamonds, 1 wool |
| `golden_horse_armor` | 1 | 6 gold ingots, 1 wool |
| `iron_horse_armor` | 1 | 6 iron ingots, 1 wool |
| `grass_block` | 1 grass block | 1 short grass, 1 dirt |
| `gunpowder` | 2 gunpowder | 1 coal or charcoal, 1 flint, 2 sand (shapeless) |
| `prismarine_shard` | 2 shards | 1 prismarine (shapeless) |
| `string` | 2 string | 1 wool of any colour (shapeless) |
| `totem_of_undying` | 1 totem | 3 gold ingots, 3 emeralds, 1 diamond |

## Commands

| Command | What it does |
| --- | --- |
| `/recipes` or `/recipes list` | Every recipe with its cost. |
| `/recipes info <name>` | The pattern (as text, so vanilla clients can read it) and the ingredients. |
| `/recipes unlock` | Add all recipes to your recipe book (also done on join). |
| `/recipes help` | List the commands. |
| `/recipes give <name> [amount]` | Operators (`recipes.admin`, level 2): take 1 to 64 of the item without crafting it. |

## Config (`config/recipes.properties`)

| Key | Default | Meaning |
| --- | --- | --- |
| `recipe.<name>.enabled` | `true` | Switch one recipe off. Needs a restart. |
| `virtualResults` | `true` | Crafted items carry the mod's id mark (`recipes:<name>`). `false` gives plain vanilla items. |
| `unlock` | `join` | `join`: all recipes go into the recipe book on join. `none`: not at all (crafting still works). |

## No duplication, no gain loops

A crafted item can never be the ingredient of one of these recipes (ingredients are vanilla items), and every way back
that the plain game offers (smelting chainmail into a nugget, 4 string into wool, 4 shards into prismarine) is priced
in `Loops.java`. Every recipe costs more than it makes in that price list, and the mod refuses to add a recipe that
does not. The unit tests check each recipe and a set of deliberately bad ones. See `docs/loop-scan.md`.

## What differs from the plugin

- The plugin's recipe shapes are not documented, so the shapes here are new (listed above).
- Lead, name tag, saddle and slime ball are left out: the plain game crafts them now.
- `/mr list` is `/recipes list`, `/mr get` is `/recipes give` (operators only, 1 to 64). No `/mr` aliases.
- Recipes also work in a crafter block (the game's own rule).
- With `virtualResults` on, a crafted item does not stack with the same item from the world (the id mark differs).

## Removing the mod

Crafted items stay valid: they are ordinary vanilla items, and the id mark is plain item data. The recipes disappear. The
game logs one `Missing data pack arbor/recipes` warning and one `unrecognized recipe` error per recipe a player knew, once.

## Check

`ARBOR_SKIP_SERVER=1 ./check.sh` builds; `scripts/unit-test.sh` runs the unit tests; `./check.sh` also runs
`scripts/run-recipes-test.sh` on a real server (port 25745). Gaps in Arbor's API: `docs/arbor-api-gaps.md`.

Licence: MIT.
