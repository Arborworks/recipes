# Changelog

## 0.1.0 (2026-12-17)

- First port of the More-Recipes plugin by Dan's Plugins, written from its documentation: 14 crafting recipes for items the
  plain game 26.3 cannot craft (blaze rod, chainmail helmet/chestplate/leggings/boots, cobweb, diamond/golden/iron horse armor,
  grass block, gunpowder, prismarine shard, string, totem of undying). Each can be switched off in `config/recipes.properties`.
- Results are plain vanilla items that stack with the ones from the world, so a world stays valid after the mod is removed.
  `virtualResults=true` adds the mod's id mark instead.
- Recipes are added to the recipe book on join (`unlock=join`, or `none`).
- `/recipes` (list, info, unlock, help, give). `give` is for operators (`recipes.admin`).
- A recipe is refused at load when it could be used in a loop that makes material; the unit tests check each recipe.
- Left out: lead, name tag, saddle and slime ball, which the plain game now crafts. No `/mr` command names from the plugin.
