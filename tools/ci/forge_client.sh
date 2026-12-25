#!/bin/bash
# Forge client check. A dedicated server lays a small railway, then the client opens that world, sets a
# goods loader, boards the engine in front of the player and drives it. The saved world must have all of
# it. Needs a display (xvfb), openbox, xdotool, wmctrl and imagemagick.
set -u
Y=-60
RUN=forge/run
fail() { echo "FAIL $1"; exit 1; }
rcon() { python3 tools/ci/rcon.py "$@"; }
# the game's window; xdotool's own search can't see it on the versions that use SDL
window() { wmctrl -l | awk '/Minecraft/ {id = $1} END {print id}'; }
# a click as long as a person's: newer versions of the game can miss one that is over at once
click() { xdotool mousedown "$1"; sleep 0.15; xdotool mouseup "$1"; }

mkdir -p $RUN/client/saves shots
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
	./gradlew :forge:runServer > server.log 2>&1 &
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
CMDS+=("setblock 4 $Y 14 zacs_ironhorse:station_name_sign[facing=north,half=lower]" "setblock 4 $((Y + 1)) 14 zacs_ironhorse:station_name_sign[facing=north,half=upper]" "setblock 11 $Y 14 zacs_ironhorse:platform_lamp" "setblock 8 $((Y + 1)) 11 zacs_ironhorse:goods_loader"
	"summon zacs_ironhorse:locomotive 8.5 $Y 12.5 {UUID:[I;0,0,0,1],IronHorseFuel:12000,IronHorseHasHeading:1,IronHorseHeadingX:10000,IronHorseHeadingZ:0}"
	"summon zacs_ironhorse:passenger_coach 6.8 $Y 12.5 {ForgeCaps:{\"zacs_ironhorse:data\":{\"zacs_ironhorse:coupled_leader\":\"00000000-0000-0000-0000-000000000001\"}}}")
rcon "${CMDS[@]}"
sleep 3; rcon "forceload remove all" "save-all flush" "stop" > /dev/null 2>&1; wait $PID
cp -r $RUN/world $RUN/client/saves/railway

printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\npauseOnLostFocus:false\ntutorialStep:none\nnarrator:0\nrenderDistance:6\nrawMouseInput:false\nfullscreen:false\nmenuBackgroundBlurriness:0\nsoundCategory_master:0.0\n' > $RUN/client/options.txt
openbox & 
timeout 20m ./gradlew :forge:runClient -PquickPlay=railway > client.log 2>&1 &
PID=$!
for try in $(seq 1 100); do
	grep -q "joined the game" client.log && break; kill -0 $PID 2>/dev/null || break; sleep 6
	# Minecraft asks about "experimental settings" before opening a flat world made by a server: choose
	# "I know what I'm doing!", with the mouse and, every other time, with the keyboard
	if grep -q "Loaded .* advancements" client.log && ! grep -q "joined the game" client.log; then
		W=$(window)
		[ -n "$W" ] || continue
		timeout 10 xdotool windowactivate --sync "$W"
		if [ $((try % 2)) = 0 ]; then
			xdotool mousemove --window "$W" 560 260; sleep 0.3; xdotool mousemove --window "$W" 586 273; sleep 0.3; click 1; how=mouse
		else
			xdotool key --delay 150 Tab Tab Return; how=keyboard
		fi
		sleep 1; echo "answered the world question with the $how (window $W, $(xdotool getmouselocation | tr '\n' ' '))"
		[ -f shots/00_question.png ] || import -window root shots/00_question.png
	fi
done
grep -q "joined the game" client.log || { import -window root shots/00_not_joined.png; tail -80 client.log; fail "the client did not get into the world"; }
echo "PASS the client opens a world with the mod"
sleep 25
W=$(window)
echo "window: $W"; timeout 10 xdotool windowactivate --sync "$W"; xdotool windowsize "$W" 1280 720; sleep 5
import -window root shots/01_spawn.png
# click the loader, put the guide book away, look down at the engine, get in, open the throttle three notches
click 3; sleep 2          # sets the goods loader, right in front, to the guide book in the player's hand
import -window root shots/01b_loader_set.png
xdotool key 5; sleep 1
for _ in 1 2 3; do timeout 5 xdotool mousemove_relative -- 0 90; sleep 0.5; done; sleep 1
import -window root shots/02_aiming.png
click 3; sleep 4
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
grep -iE "(WARN|ERROR|Exception).*zacs_ironhorse|zacs_ironhorse.*(missing|unable|failed|couldn't|invalid)|at com\.zacmods" client.log | head -40
if grep -qiE "ERROR\].*zacs_ironhorse|at com\.zacmods|has crashed|Crash Report" client.log; then fail "errors in the client log"; fi
# is what the mod keeps for a chunk (here the loader's setting) in the saved world?
kept() {
	python3 - "$1" <<'PY'
import glob, gzip, re, sys
for path in glob.glob(sys.argv[1] + '/**/capabilities.dat', recursive=True):
    with gzip.open(path) as f:
        found = re.search(rb'zacs_ironhorse:loader_settings.{0,60}?minecraft:written_book', f.read(), re.S)
    if found:
        print('the loader setting is in', path)
        sys.exit(0)
sys.exit(1)
PY
}
fail=0
kept $RUN/client/saves/railway && echo "PASS the goods loader's setting is saved with the world" || { echo "FAIL the goods loader's setting was not saved"; fail=1; }
# the engine started at 8.5: read where the saved world has it now
rm -rf $RUN/world; cp -r $RUN/client/saves/railway $RUN/world
server
rcon "forceload add -16 -16 200 48" > /dev/null; sleep 6
engine=$(rcon "data get entity 00000000-0000-0000-0000-000000000001 Pos" | grep -oE '\[[-0-9.]+d' | tr -d '[d')
coach=$(rcon "data get entity @e[type=zacs_ironhorse:passenger_coach,x=-16,y=-62,z=12,dx=220,dy=4,dz=1,limit=1] Pos" | grep -oE '\[[-0-9.]+d' | tr -d '[d')
rcon "stop" > /dev/null 2>&1; wait $PID
echo "engine: 8.5 -> $engine, coach behind it: 6.8 -> $coach"
python3 -c "import sys; sys.exit(0 if float('$engine' or 0) > 13 and 0 < float('$engine') - float('$coach' or 0) < 3 else 1)" || fail "the engine was not driven, or left its coach behind"
echo "PASS the player boarded the engine, drove it and it pulled its coach"
# that server read the world and saved it again
kept $RUN/world && echo "PASS the setting is still there after the world is opened again" || { echo "FAIL the setting was lost when the world was opened again"; fail=1; }
[ $fail -eq 0 ] || exit 1
echo "CLIENT CHECKS PASSED"
