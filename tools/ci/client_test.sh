#!/bin/bash
# Client check, for Fabric or Forge: tools/ci/client_test.sh fabric|forge
# A dedicated server (the dev setup) lays a small railway with an engine coupled to a coach, then the
# real client opens that world, boards the engine in front of the player with the mouse and drives it
# with the keyboard, taking screenshots. Afterwards the saved world must show the engine moved and its
# coach followed. Needs a display (xvfb), openbox, xdotool, wmctrl and imagemagick.
set -u
LOADER=$1
Y=-60
RUN=$LOADER/run
if [ "$LOADER" = fabric ]; then
	CLIENT_DIR=$RUN          # Loom runs the client and the server in the same folder
	SERVER_ARGS=(--args=nogui)
	# Fabric saves the coupling (a data attachment) under fabric:attachments
	LEADER_NBT='{"fabric:attachments":{"zacs_ironhorse:coupled_leader":"00000000-0000-0000-0000-000000000001"}}'
else
	CLIENT_DIR=$RUN/client
	SERVER_ARGS=()
	# Forge saves it in the mod's capability, under ForgeCaps
	LEADER_NBT='{ForgeCaps:{"zacs_ironhorse:data":{"zacs_ironhorse:coupled_leader":"00000000-0000-0000-0000-000000000001"}}}'
fi
fail() { echo "FAIL $1"; exit 1; }
rcon() { python3 tools/ci/rcon.py "$@"; }

mkdir -p $CLIENT_DIR/saves shots
echo "eula=true" > $RUN/eula.txt
cat > $RUN/server.properties <<'PROPS'
enable-rcon=true
rcon.password=test
rcon.port=25575
gamemode=creative
level-type=minecraft\:flat
generate-structures=false
generator-settings={"layers"\:[{"block"\:"minecraft\:bedrock","height"\:1},{"block"\:"minecraft\:dirt","height"\:2},{"block"\:"minecraft\:grass_block","height"\:1}],"biome"\:"minecraft\:plains"}
online-mode=false
spawn-protection=0
pause-when-empty-seconds=0
PROPS
server() {
	./gradlew :$LOADER:runServer "${SERVER_ARGS[@]}" > server.log 2>&1 &
	PID=$!
	for _ in $(seq 1 120); do grep -q "Done (" server.log && break; kill -0 $PID 2>/dev/null || break; sleep 4; done
	grep -q "Done (" server.log || { tail -60 server.log; fail "the server did not start"; }
}
server
rcon "forceload add -16 -16 80 48" > /dev/null; sleep 8
CMDS=("time set noon" "gamerule spawnRadius 0" "gamerule respawn_radius 0" "gamerule doMobSpawning false" "gamerule spawn_mobs false" "kill @e[type=!player]" "setworldspawn 8 $Y 9"
	"fill 0 $Y 12 79 $Y 12 minecraft:rail[shape=east_west]" "fill 0 $Y 17 79 $Y 17 minecraft:rail[shape=east_west]")
X=0
for s in diesel_shunter electric_locomotive passenger_coach dining_car sleeping_car observation_car caboose coal_wagon log_wagon goods_wagon container_flat box_van mail_van; do
	CMDS+=("summon zacs_ironhorse:$s $X.5 $Y 17.5"); X=$((X + 2))
done
CMDS+=("setblock 4 $Y 14 zacs_ironhorse:station_name_sign[facing=north,half=lower]" "setblock 4 $((Y + 1)) 14 zacs_ironhorse:station_name_sign[facing=north,half=upper]" "setblock 11 $Y 14 zacs_ironhorse:platform_lamp"
	"summon zacs_ironhorse:locomotive 8.5 $Y 12.5 {UUID:[I;0,0,0,1],IronHorseFuel:12000,IronHorseHasHeading:1,IronHorseHeadingX:10000,IronHorseHeadingZ:0}"
	"summon zacs_ironhorse:passenger_coach 6.8 $Y 12.5 $LEADER_NBT")
rcon "${CMDS[@]}"
sleep 3; rcon "forceload remove all" "save-all flush" "stop" > /dev/null 2>&1; wait $PID
rm -rf $CLIENT_DIR/saves/railway; cp -r $RUN/world $CLIENT_DIR/saves/railway

printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\npauseOnLostFocus:false\ntutorialStep:none\nnarrator:0\nrenderDistance:6\nrawMouseInput:false\nfullscreen:false\nmenuBackgroundBlurriness:0\nsoundCategory_master:0.0\n' > $CLIENT_DIR/options.txt
openbox &
# Fabric's Loom starts its own virtual display for the client when it sees it's on CI. Find the
# display the game is really on and work there (with a window manager of its own).
adopt_display() {
	local pid d a
	pid=$(pgrep -f "KnotClient|forgeclient|quickPlaySingleplayer" | while read p; do tr '\0' '\n' < /proc/$p/environ 2>/dev/null | grep -q '^DISPLAY=' && echo $p; done | tail -1)
	[ -n "$pid" ] || return 0
	d=$(tr '\0' '\n' < /proc/$pid/environ | sed -n 's/^DISPLAY=//p')
	a=$(tr '\0' '\n' < /proc/$pid/environ | sed -n 's/^XAUTHORITY=//p')
	if [ -n "$d" ] && [ "$d" != "$DISPLAY" ]; then
		echo "the game is on display $d, not $DISPLAY: using it"
		export DISPLAY=$d XAUTHORITY=$a
		openbox &
		sleep 2
	fi
}
if [ "$LOADER" = fabric ]; then
	timeout 20m ./gradlew :fabric:runClient --args="--quickPlaySingleplayer railway" > client.log 2>&1 &
else
	timeout 20m ./gradlew :forge:runClient -PquickPlay=railway > client.log 2>&1 &
fi
PID=$!
for _ in $(seq 1 100); do
	grep -q "joined the game" client.log && break; kill -0 $PID 2>/dev/null || break; sleep 6
	adopt_display
	# Minecraft asks about "experimental settings" before opening a flat world made by a server: "I know what I'm doing!"
	if grep -q "Loaded .* advancements" client.log && ! grep -q "joined the game" client.log; then
		W=$(xdotool search --onlyvisible --name Minecraft | tail -1)
		[ -n "$W" ] && xdotool windowactivate --sync "$W" mousemove --window "$W" 586 273 sleep 0.5 click 1
		# if the click missed, the first button also takes Tab then Enter
		sleep 3; grep -q "joined the game" client.log || { [ -n "$W" ] && xdotool key --window "$W" Tab Return; }
	fi
done
grep -q "joined the game" client.log || { import -window root shots/00_not_joined.png; tail -80 client.log; fail "the client did not get into the world"; }
echo "PASS the client opens a world with the mod"
adopt_display
sleep 25
echo "---- client display ----"
grep -aiE "Backend library|OpenGL|GLFW|LWJGL|GL_" client.log | head -10
xwininfo -root -tree | grep -iE "minecraft|glfw|\"" | head -20
echo "script: DISPLAY=${DISPLAY:-} XAUTHORITY=${XAUTHORITY:-}"
for p in $(pgrep -f "quickPlaySingleplayer|KnotClient|DevLaunchInjector" ); do echo "process $p: $(tr '\0' '\n' < /proc/$p/environ 2>/dev/null | grep -E '^(DISPLAY|XAUTHORITY|WAYLAND_DISPLAY)=' | tr '\n' ' ')"; done | head -6
W=$(xdotool search --onlyvisible --name Minecraft | tail -1)
[ -n "$W" ] || W=$(xdotool search --name Minecraft | tail -1)
[ -n "$W" ] || W=$(xdotool search --class Minecraft | tail -1)
echo "window: $W"; xdotool windowactivate --sync "$W" windowsize "$W" 1280 720; sleep 5
import -window root shots/01_spawn.png
# put the guide book away, look down at the engine, get in, open the throttle three notches
xdotool key 5; sleep 1
for _ in 1 2 3; do xdotool mousemove_relative --sync -- 0 90; sleep 0.5; done; sleep 1
import -window root shots/02_aiming.png
xdotool click 3; sleep 4
import -window root shots/03_boarded.png
for _ in 1 2 3; do xdotool keydown w; sleep 0.4; xdotool keyup w; sleep 0.6; done
sleep 3; import -window root shots/04_driving.png
xdotool key F5; sleep 3; import -window root shots/05_driving_outside.png
kill -0 $PID 2>/dev/null || { tail -80 client.log; fail "the client stopped"; }
# get off, then close the window so the game saves the world
xdotool keydown shift; sleep 0.5; xdotool keyup shift; sleep 3
import -window root shots/06_got_off.png
wmctrl -c Minecraft
for _ in $(seq 1 45); do kill -0 $PID 2>/dev/null || break; sleep 2; done
echo "---- warnings and errors about the mod ----"
grep -aiE "(WARN|ERROR|Exception).*zacs_ironhorse|zacs_ironhorse.*(missing|unable|failed|couldn't|invalid)|at com\.zacmods" client.log | grep -v "No data fixer registered" | head -40
# A development run logs "No data fixer registered" for every modded entity type (vanilla only checks in development).
if grep -aiE "ERROR\].*zacs_ironhorse|at com\.zacmods|has crashed|Crash Report" client.log | grep -qv "No data fixer registered"; then fail "errors in the client log"; fi
# the engine started at 8.5: read where the saved world has it now
rm -rf $RUN/world; cp -r $CLIENT_DIR/saves/railway $RUN/world
server
rcon "forceload add -16 -16 200 48" > /dev/null; sleep 6
engine=$(rcon "data get entity 00000000-0000-0000-0000-000000000001 Pos" | grep -oE '\[[-0-9.]+d' | tr -d '[d')
coach=$(rcon "data get entity @e[type=zacs_ironhorse:passenger_coach,x=-16,y=-62,z=12,dx=220,dy=4,dz=1,limit=1] Pos" | grep -oE '\[[-0-9.]+d' | tr -d '[d')
rcon "stop" > /dev/null 2>&1; wait $PID
echo "engine: 8.5 -> $engine, coach behind it: 6.8 -> $coach"
python3 -c "import sys; sys.exit(0 if float('$engine' or 0) > 13 and 0 < float('$engine') - float('$coach' or 0) < 3 else 1)" || fail "the engine was not driven, or left its coach behind"
echo "PASS the player boarded the engine, drove it and it pulled its coach"
echo "CLIENT CHECKS PASSED"
