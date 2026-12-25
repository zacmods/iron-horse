#!/bin/bash
# World upgrade test: makes a world on the first version, opens it on each of the others in turn and
# checks that the trains and everything the mod saves are still there.
#   upgrade.sh LOADER VERSION...      (each version's branch is checked out in versions/VERSION)
set -u
LOADER=$1; shift
ROOT=$PWD
CI=$(cd "$(dirname "$0")" && pwd)
Y=-60
WORLD=
FAIL=0
BOOT=0
LEADER=00000000-0000-0000-0000-000000000001
# where the loader keeps the mod's data on an entity
if [ "$LOADER" = forge ]; then DATA='ForgeCaps."zacs_ironhorse:data"'; else DATA="\"$LOADER:attachments\""; fi
COUPLED="{\"zacs_ironhorse:coupled_leader\":\"$LEADER\"}"
if [ "$LOADER" = forge ]; then COUPLED="ForgeCaps:{\"zacs_ironhorse:data\":$COUPLED}"; else COUPLED="\"$LOADER:attachments\":$COUPLED"; fi

rcon() { python3 "$CI/rcon.py" "$@"; }
pass() { echo "RESULT PASS $1"; }
bad() { echo "RESULT FAIL $1"; FAIL=1; }
where() { rcon "data get entity @e[tag=$1,limit=1] Pos" | grep -oE '\[[-0-9.]+d' | head -1 | tr -d '[d'; }

start() {
	BOOT=$((BOOT + 1)); V=$1; DIR=$ROOT/versions/$V; RUN=$DIR/$LOADER/run; LOG=$ROOT/server-$BOOT-$V.log
	echo "==== boot $BOOT: Minecraft $V, $LOADER ===="
	mkdir -p "$RUN"; echo "eula=true" > "$RUN/eula.txt"
	cat > "$RUN/server.properties" <<'PROPS'
enable-rcon=true
rcon.password=test
rcon.port=25575
level-type=minecraft\:flat
generate-structures=false
generator-settings={"layers"\:[{"block"\:"minecraft\:bedrock","height"\:1},{"block"\:"minecraft\:dirt","height"\:2},{"block"\:"minecraft\:grass_block","height"\:1}],"biome"\:"minecraft\:plains"}
online-mode=false
spawn-protection=0
pause-when-empty-seconds=0
PROPS
	if [ -n "$WORLD" ] && [ "$WORLD" != "$RUN/world" ]; then rm -rf "$RUN/world"; cp -r "$WORLD" "$RUN/world"; fi
	WORLD=$RUN/world
	cd "$DIR"; ./gradlew ":$LOADER:runServer" $([ "$LOADER" = fabric ] && echo --args=nogui) > "$LOG" 2>&1 &
	PID=$!
	cd "$ROOT"
	for _ in $(seq 1 150); do grep -q "Done (" "$LOG" && break; kill -0 $PID 2>/dev/null || break; sleep 4; done
	grep -q "Done (" "$LOG" || { tail -60 "$LOG"; bad "$V: the server did not start"; exit 1; }
	sleep 5
}

stop() {
	rcon "save-all flush" "stop" > /dev/null 2>&1; wait $PID; (cd "$DIR" && ./gradlew --stop > /dev/null)
	grep -iE 'attachment|zacs_ironhorse|game ?rule' "$LOG" | grep -E 'WARN|ERROR' | grep -v 'No data fixer registered' | sort -u | cut -c1-700 | head -20
}

verify() {
	rcon "forceload add -16 -16 80 32" > /dev/null; sleep 8
	# touch the sign's chunk, so this version writes it out again
	rcon "setblock 21 -50 -10 minecraft:$([ $((BOOT % 2)) = 0 ] && echo stone || echo glass)" > /dev/null
	rcon "data get entity @e[tag=upcoach,limit=1] $DATA" | tee reply.out
	if grep -q "$LEADER" reply.out; then pass "$V: the coach is still coupled"; else bad "$V: the coach lost its coupling"; fi
	# 1.21.11 renamed the game rules; the world's own settings must come through
	if rcon "gamerule keepInventory" "gamerule keep_inventory" | tee rule.out | grep -q "set to: true"; then pass "$V: the world's game rules are kept"; else cat rule.out; bad "$V: the world's game rules were reset"; fi
	a=$(where far); sleep 15; b=$(where far)
	echo "far train: $a -> $b"
	if python3 -c "import sys; sys.exit(0 if float('$b' or 0) > float('$a' or 1e9) + 5 else 1)"; then
		pass "$V: the train far from anyone was woken and carries on"
	else
		bad "$V: the train far from anyone was not woken"
	fi
}

saved() {
	if python3 "$CI/chunk_data.py" check "$WORLD" "$LOADER"; then pass "$V: station name and loader setting are kept"; else bad "$V: station name or loader setting lost"; fi
}

# ---- the world, on the first version ----
start "$1"
rcon "gamerule keepInventory true" > /dev/null
rcon "forceload add -16 -16 80 32" "forceload add 1000 32 2800 47" > /dev/null; sleep 25
for f in "" " replace minecraft:air"; do
	rcon "fill 0 $Y 0 79 $Y 0 minecraft:rail[shape=east_west]$f" "fill 1000 $Y 40 2799 $Y 40 minecraft:rail[shape=east_west]$f"; sleep 3
done
rcon "setblock 20 $Y -6 zacs_ironhorse:station_name_sign[facing=south,half=lower]" "setblock 20 $((Y + 1)) -6 zacs_ironhorse:station_name_sign[facing=south,half=upper]" \
	"summon zacs_ironhorse:locomotive 12.5 $Y 0.5 {Tags:[\"upengine\"],UUID:[I;0,0,0,1]}" \
	"summon zacs_ironhorse:passenger_coach 10.8 $Y 0.5 {Tags:[\"upcoach\"],$COUPLED}" \
	"summon zacs_ironhorse:diesel_shunter 1002.5 $Y 40.5 {Tags:[\"far\"],IronHorseAutomatic:1,IronHorseCruiseNotch:4,IronHorseFuel:24000,IronHorseHasHeading:1,IronHorseHeadingX:10000,IronHorseHeadingZ:0}"
sleep 4
rcon "forceload remove 1000 32 2800 47" > /dev/null; sleep 10
stop
python3 "$CI/chunk_data.py" put "$WORLD" "$LOADER" || exit 1

# ---- once more on the same version, then on each newer one ----
for V in "$1" "$@"; do
	[ "$BOOT" -ge 2 ] && [ "$V" = "$1" ] && continue
	start "$V"; verify
	if [ "$V" = "${*: -1}" ]; then
		rcon "data merge entity @e[tag=upengine,limit=1] {IronHorseAutomatic:1,IronHorseCruiseNotch:4,IronHorseFuel:24000,IronHorseHasHeading:1,IronHorseHeadingX:10000,IronHorseHeadingZ:0}" > /dev/null
		a=$(where upcoach); sleep 8; b=$(where upcoach); echo "coach behind the engine: $a -> $b"
		if python3 -c "import sys; sys.exit(0 if float('$b' or 0) > float('$a' or 1e9) + 5 else 1)"; then pass "$V: the engine pulls the coach away"; else bad "$V: the engine left the coach behind"; fi
	fi
	stop; saved
done
[ $FAIL -eq 0 ] && echo "RESULT ALL UPGRADE CHECKS PASSED"
exit $FAIL
