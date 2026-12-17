#!/usr/bin/env bash
# Proves recipes on a real 26.3 server with the arbor agent and arbor's scripted client (join_bot.py).
#
#   JAVA_HOME=<jdk 25> MC_SERVER_JAR=<official server.jar> ARBOR_REPO=<arbor checkout> \
#     ARBOR_SERVER_DIR=<empty folder with the accepted eula.txt> scripts/run-recipes-test.sh
#
# Run 1 (all recipes on, virtualResults=true): the data pack arbor/recipes is enabled, the bot joins and learns the 14 recipes, and a
#   player without permission cannot use /recipes give. /recipes list, info and unlock answer. A crafter makes
#   chainmail boots from 4 iron nuggets (the stack carries the item's own id and is a vanilla chainmail boots), makes
#   nothing from 3 nuggets, and makes 2 gunpowder from the shapeless recipe. An operator takes 2 boots with /recipes
#   give; the bot's inventory is saved when the server stops.
# Run 2 (cobweb switched off, plain results as by default): 13 recipes load, the saved boots are still in the bot's inventory,
#   a crafter given the cobweb pattern makes nothing, /recipes give cobweb is refused, /recipes list says so.
# Run 3 (mod removal): the same world on the plain game, no agent. The boots are ordinary chainmail boots (the id mark
#   stays inside the item's custom data), the recipe pack is gone (vanilla's one-time warning and one error line per
#   recipe the player knew are expected, nothing else), and the crafter given nuggets makes nothing.
# Loopback only (127.0.0.1), offline mode; the server is stopped by its own PID every time.
# Not covered here: what the furnace gives back for crafted boots (the unit tests price it from a scan of the jar).
set -euo pipefail
HERE="$(cd "$(dirname "$0")/.." && pwd)"
: "${JAVA_HOME:?set JAVA_HOME to a JDK 25}"
: "${MC_SERVER_JAR:?set MC_SERVER_JAR to the official server jar}"
: "${ARBOR_SERVER_DIR:?set ARBOR_SERVER_DIR to the test server folder}"
if [ -z "${ARBOR_REPO:-}" ]; then ARBOR_REPO="$HERE/../arbor"; [ -d "$ARBOR_REPO" ] || ARBOR_REPO="$HERE/../mc-arbor"; fi
ARBOR_REPO="$(cd "$ARBOR_REPO" && pwd)"
DIR="$ARBOR_SERVER_DIR"
PORT="${ARBOR_PORT:-25745}"
source "$ARBOR_REPO/scripts/test-server-lib.sh"

arbor_port_free "$PORT" || { echo "port $PORT is in use; set ARBOR_PORT" >&2; exit 1; }
arbor_prepare_dir "$DIR" "$PORT" 1
rm -f "$DIR"/mods/*.jar
cp "$HERE/build/libs/recipes.jar" "$DIR/mods/"
export ARBOR_AGENT="$ARBOR_REPO/build/jars/arbor-agent.jar"
BOT="$ARBOR_REPO/scripts/join_bot.py"
c() { echo "$*" >&3; }
bot() { # name seconds "command": the bot joins, runs one command, leaves (output printed and kept in bot-<name>.log)
  python3 -I "$BOT" "$PORT" "$1" "$(bot_stay "$2")" --items "--run=$3" > "bot-$1.log" 2>&1 || true
  echo "## $1: /$3"; grep -v 'chat component' "bot-$1.log" | tail -25; sleep 3
}
since() { tail -n +"$(( $1 + 1 ))" "$LOG"; } # the log after line number $1

pulse() { c "setblock 0 99 0 minecraft:air"; sleep 1; c "setblock 0 99 0 minecraft:redstone_block"; sleep 2; }
clear_crafter() { for i in 0 1 2 3 4 5 6 7 8; do c "item replace block 0 100 0 container.$i with minecraft:air"; done
  for i in 0 1 2 3 4 5; do c "item replace block 0 101 0 container.$i with minecraft:air"; done; sleep 1; }
build_crafter() { c "forceload add 0 0"; c "setblock 0 100 0 minecraft:crafter[orientation=up_north]"; c "setblock 0 101 0 minecraft:chest"; sleep 2; }
crafted() { # pattern tries: pulses the crafter until the chest shows an item matching the pattern; the matching line goes to crafted.line
  local n
  for _ in $(seq 1 "$2"); do
    n=$(wc -l < "$LOG"); pulse; c "data get block 0 101 0 Items"; sleep 2
    if since "$n" | grep -E 'has the following block data: ' | grep -qE "$1"; then
      since "$n" | grep -E 'has the following block data: ' | grep -E "$1" | tail -1 > crafted.line; return 0
    fi
  done
  return 1
}
nothing_crafted() { # pattern pulses: after that many pulses the chest must not show an item matching the pattern
  local n; n=$(wc -l < "$LOG")
  for _ in $(seq 1 "$2"); do pulse; done
  c "data get block 0 101 0 Items"; sleep 3
  ! since "$n" | grep -E 'has the following block data: ' | grep -qE "$1"
}
no_errors() { # log...
  if grep -E 'threw|Exception' "$@" | grep -vE 'Minecraft Services Discovery|minecraftservices\.com|MinecraftClientException: Services are unavailable'; then
    echo "an error is in the server log" >&2; exit 1; fi
  ! grep -E "Couldn't (parse|load).*recipes|Parsing error.*recipes" "$@" || { echo "a recipe failed to load" >&2; exit 1; }
}

cd "$DIR"
on_exit() { # a failed run: keep the logs in ARBOR_FAIL_DIR (if set), then stop the server and WAIT, so nothing writes while the folder is deleted
  local rc=$?
  trap - EXIT
  if [ "$rc" != 0 ]; then
    for f in bot*.log; do [ -f "$f" ] && { echo "---- $f (end)"; grep -v 'chat component' "$f" | tail -40; }; done >&2
    if [ -n "${ARBOR_FAIL_DIR:-}" ]; then mkdir -p "$ARBOR_FAIL_DIR" && cp -- *.log "$ARBOR_FAIL_DIR/" || true; fi
  fi
  local server="$PID"
  arbor_cleanup
  [ -z "$server" ] || wait "$server" 2>/dev/null || true
  exit "$rc"
}
trap on_exit EXIT

echo "---- run 1: all recipes on, results marked with the mod's id"
mkdir -p config
printf 'virtualResults=true\n' > config/recipes.properties
start_server console.log
wait_for 'loaded: /recipes, 14 of 14 recipes added' 60
wait_for 'Done (' 240
c "datapack list enabled"
wait_for 'data pack.* enabled: .*arbor/recipes' 30
bot ArborBot 12 "recipes give chainmail_boots 1"
expect 'ArborBot learned 14 recipe' console.log "the join unlocked all 14 recipes"
expect 'got reply: .*command\.unknown\.(argument|command)' bot-ArborBot.log "a player without permission cannot use /recipes give"
bot ArborBot 9 "recipes list"
expect 'got reply: .*chainmail_boots - Chainmail Boots: 4 Iron Nugget' bot-ArborBot.log "/recipes list shows the boots and their cost"
expect 'got reply: .*gunpowder - Gunpowder x2: 1 any Coals, 1 Flint, 2 Sand' bot-ArborBot.log "/recipes list shows the shapeless recipe"
bot ArborBot 9 "recipes info chainmail_boots"
expect 'got reply: .*\[N\]\[ \]\[N\]' bot-ArborBot.log "/recipes info draws the pattern"
expect 'got reply: .*N = Iron Nugget' bot-ArborBot.log "/recipes info names the ingredient"
bot ArborBot 9 "recipes info nothing"
expect 'got reply: .*No recipe called nothing' bot-ArborBot.log "an unknown recipe is refused"
bot ArborBot 9 "recipes unlock"
expect 'got reply: .*Nothing new' bot-ArborBot.log "/recipes unlock after the join unlock adds nothing"

build_crafter
clear_crafter
c "item replace block 0 100 0 container.0 with minecraft:iron_nugget"
c "item replace block 0 100 0 container.2 with minecraft:iron_nugget"
c "item replace block 0 100 0 container.3 with minecraft:iron_nugget"
sleep 1
nothing_crafted 'chainmail_boots' 3 || { echo "3 nuggets made something" >&2; exit 1; }
echo "proof: 3 iron nuggets in the boots pattern make nothing"
c "item replace block 0 100 0 container.5 with minecraft:iron_nugget"
sleep 1
crafted 'chainmail_boots' 15 || { echo "the crafter made no boots" >&2; tail -20 "$LOG" >&2; exit 1; }
expect 'id: "minecraft:chainmail_boots"' crafted.line "the crafted boots are chainmail boots"
expect 'arbor_id: "recipes:chainmail_boots"' crafted.line "the crafted boots carry the item's own id"
clear_crafter
echo "proof: 4 nuggets craft chainmail boots (a vanilla item with the mod's id mark)"
c "item replace block 0 100 0 container.0 with minecraft:coal"
c "item replace block 0 100 0 container.1 with minecraft:flint"
c "item replace block 0 100 0 container.2 with minecraft:sand"
c "item replace block 0 100 0 container.3 with minecraft:sand"
sleep 1
crafted 'gunpowder' 15 || { echo "the crafter made no gunpowder" >&2; exit 1; }
expect 'count: 2' crafted.line "the shapeless recipe makes 2 gunpowder"
clear_crafter
echo "proof: the shapeless gunpowder recipe makes 2"

c "op ArborBot"
sleep 2
bot ArborBot 9 "recipes give chainmail_boots 2"
expect 'got reply: .*Gave 2 Chainmail Boots' bot-ArborBot.log "an operator takes 2 boots"
expect 'recipes:chainmail_boots' bot-ArborBot.log "the boots in the inventory carry the id mark"
bot ArborBot 9 "recipes give chainmail_boots 99"
expect 'got reply: .*between 1 and 64' bot-ArborBot.log "the amount is limited"
c "deop ArborBot"
stop_server
no_errors console.log

echo "---- run 2: cobweb switched off, plain results (the default), the saved boots still there"
printf 'recipe.cobweb.enabled=false\n' > config/recipes.properties
start_server console2.log
wait_for 'loaded: /recipes, 13 of 14 recipes added' 60
wait_for 'Done (' 240
python3 -I "$BOT" "$PORT" ArborBot "$(bot_stay 20)" --items > bot2.log 2>&1 &
BOTPID=$!
wait_for 'ArborBot joined the game' 60
sleep 4
c "data get entity ArborBot Inventory"
wait_for 'ArborBot has the following entity data' 30
expect 'recipes:chainmail_boots' console2.log "the boots survived the restart"
c "op ArborBot"
wait "$BOTPID" 2>/dev/null || true
sleep 2
bot ArborBot 9 "recipes give cobweb"
expect 'got reply: .*No active recipe called cobweb' bot-ArborBot.log "a switched-off recipe cannot be given"
bot ArborBot 9 "recipes list"
expect 'got reply: .*cobweb - Cobweb: 5 String \(switched off\)' bot-ArborBot.log "/recipes list marks the switched-off recipe"
clear_crafter
for i in 0 2 4 6 8; do c "item replace block 0 100 0 container.$i with minecraft:string"; done
sleep 1
nothing_crafted 'cobweb' 3 || { echo "a switched-off recipe crafted" >&2; exit 1; }
echo "proof: a switched-off recipe does not craft"
clear_crafter
c "item replace block 0 100 0 container.0 with minecraft:coal"
c "item replace block 0 100 0 container.1 with minecraft:flint"
c "item replace block 0 100 0 container.2 with minecraft:sand"
c "item replace block 0 100 0 container.3 with minecraft:sand"
sleep 1
crafted 'gunpowder' 15 || { echo "the crafter made no gunpowder" >&2; exit 1; }
if grep -q arbor_id crafted.line; then echo "a plain result carries the id mark" >&2; cat crafted.line >&2; exit 1; fi
clear_crafter
echo "proof: by default a crafted item is a plain vanilla item"
c "deop ArborBot"
stop_server
no_errors console2.log

echo "---- run 3: mod removed, the plain game on the same world"
start_server_vanilla console3.log
wait_for 'Done (' 240
python3 -I "$BOT" "$PORT" ArborBot "$(bot_stay 12)" --items > bot3.log 2>&1 &
BOTPID=$!
wait_for 'ArborBot joined the game' 30
sleep 4
c "data get entity ArborBot Inventory"
wait_for 'ArborBot has the following entity data' 30
wait "$BOTPID" || true
expect 'ArborBot has the following entity data.*minecraft:chainmail_boots' console3.log "the boots are chainmail boots on the plain game"
expect 'arbor_id.*recipes:chainmail_boots' console3.log "the id mark is plain item data (custom_data)"
expect 'Missing data pack arbor/recipes' console3.log "the plain game noticed the recipe pack is gone"
expect 'unrecognized recipe: .*recipes:chainmail_boots\] removed now' console3.log "the plain game dropped the known recipes"
! grep -q '\[arbor' console3.log || { echo "the plain game ran the agent" >&2; exit 1; }
clear_crafter
for i in 0 2 3 5; do c "item replace block 0 100 0 container.$i with minecraft:iron_nugget"; done
sleep 1
nothing_crafted 'chainmail_boots' 3 || { echo "the plain game still crafts the recipe" >&2; exit 1; }
echo "proof: after removal the boots stay ordinary boots and the recipes are gone"
! grep -vE 'Minecraft Services Discovery|minecraftservices\.com|MinecraftClientException: Services are unavailable' console3.log \
  | grep -vE 'Missing data pack arbor/|Tried to load unrecognized recipe: ResourceKey\[minecraft:recipe / [a-z0-9_.-]+:[a-z0-9_./-]+\] removed now\.' \
  | grep -E 'ERROR|Exception|Failed to|Missing' || { echo "the plain game logged errors" >&2; exit 1; }
stop_server
trap - EXIT
echo "recipes server test: PASS"
