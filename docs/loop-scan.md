# How the "no gain loop" table was made

A recipe must not let a player turn the result back into the ingredients and end up with at least as much as they put in.
Two things keep that true:

1. Ingredients of this mod's recipes are plain vanilla items. A crafted result (a vanilla item with the mod's id mark in its
   custom data) is, to the game, the same item as the natural one, so no recipe here can ask for a crafted item in particular.
2. `Loops.java` prices every item that can be part of a way back (a potential function, see its comment) and `LoopsTest`
   checks each recipe, and that the checker catches deliberately bad ones.

The ways back that the plain game has were found by scanning every recipe file of the 26.3 server jar:

    python3 -I scripts/scan-vanilla-recipes.py [<arbor-dl>/inner/META-INF/versions/26.3/server-26.3.jar]

It prints every recipe that takes one of the items named in `Catalog.java`. Reading the output:

- Chainmail helmet, chestplate, leggings and boots, iron horse armor: smelting or blasting gives one iron nugget. Golden
  horse armor gives one gold nugget. Diamond horse armor has no way back (only the one-way netherite upgrade).
- Iron and gold ingots and nuggets convert 1:9 and 9:1 (neutral). Blocks of them are neutral too.
- Four string make a wool. No recipe turns wool or a cobweb back into string, so the mod's wool-to-string recipe
  (1 wool to 2 string) loses 2 string on every round trip of 4 string.
- Four prismarine shards make a prismarine block; stonecutting and crafting only make shapes (slab, stairs, wall, bricks)
  that nothing turns back into shards. The mod's prismarine-to-shards recipe (1 to 2) loses on a round trip.
- Blaze rod, gunpowder, totem, grass block, cobweb and diamond horse armor lead only to things that never come back as
  one of this mod's ingredients (blaze powder, TNT, fireworks, brewing stand, ...).

Not covered: a way back that a datapack or another mod adds. Those are outside this mod; the switches in
`config/recipes.properties` can turn any recipe off.
