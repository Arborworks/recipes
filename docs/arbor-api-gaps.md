# Arbor API gaps found while porting More-Recipes

Things that are left out or only partly done because Arbor 0.8.0 has no public API for them.

1. **Switching a recipe on or off while running.** `Content.recipe` takes effect at server start (or on `/reload`), and there is
   no call to remove one. A changed `recipe.<name>.enabled` therefore needs a restart. A `Content.removeRecipe(id)` plus a
   config reload hook that may add recipes would fix it.
2. **Stacking with the natural item.** With `virtualResults=true` a crafted result carries the mod's id mark (the only way a virtual item can be
   told apart), and the mark stops it stacking with an item of the same kind from the world. The default,
   `virtualResults=false`, gives plain vanilla results instead (then the mod cannot tell its items from others). A recipe
   result flag "plain item, no mark" per recipe is not needed, but an ignore-for-stacking marker would help.
3. **Unlocking by progress.** The plugin's recipes were always known. Here recipes are added to the recipe book on join
   (`Player.awardRecipes`). Vanilla unlocks a recipe when an ingredient is picked up (an advancement trigger); the API cannot
   register such a trigger, and cannot read which recipes a player knows (`/recipes unlock` can only count what is new).
4. **Crafting event.** There is no event when an item is crafted, so the mod cannot count, log or limit crafting, or
   refuse a recipe to players without a permission. A recipe works for everyone, also in a crafter block.
5. **Reading recipes back.** There is no way to list the recipes of the server (vanilla or other mods) or to read a
   recipe's ingredients; `/recipes info` prints the mod's own catalog, not what the game holds.
6. **Removing the mod leaves one-time log errors.** The plain game logs one `Tried to load unrecognized recipe` error per
   recipe a player knew, once, and a `Missing data pack arbor/recipes` warning. The items themselves stay valid.
7. **Recipe book categories.** `RecipeSpec` has no category or group, so the extra recipes appear under the game's default
   category in the recipe book.
