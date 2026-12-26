#!/usr/bin/env bash
# Runs the dedicated-server scenario: places every block and vehicle over RCON, sets trains running
# (one far from any player or forceload), restarts the server and checks the far train carried on.
# Writes server.log, rcon.out, wires.out, sign.out, far1.out, far2.out and trolley.out in the current folder;
# server_check.sh then reads them.
#
# Usage: server_test.sh <command that starts the server>
# The server's own folder (where server.properties goes) is $GAME_DIR, "run" unless set: the dev
# setup runs the game in <loader>/run, a real server in its own folder (GAME_DIR=.).
set -u
GAME_DIR=${GAME_DIR:-run}
CI=$(cd "$(dirname "$0")" && pwd)
START=("$@")
start_server() {
  "${START[@]}" > "$1" 2>&1 &
  PID=$!
}
mkdir -p "$GAME_DIR"
echo "eula=true" > "$GAME_DIR/eula.txt"
cat > "$GAME_DIR/server.properties" <<'PROPS'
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
start_server server.log
PID=$!
for i in $(seq 1 120); do
  grep -q "Done (" server.log && break
  if grep -qE "Exception|crash report" server.log; then break; fi
  kill -0 $PID 2>/dev/null || break
  sleep 5
done
grep -q "Done (" server.log || { tail -80 server.log; echo "SERVER DID NOT START"; exit 1; }
sleep 5
Y=-60
STOCK="locomotive diesel_shunter electric_locomotive passenger_coach dining_car sleeping_car observation_car caboose coal_wagon log_wagon goods_wagon container_flat box_van mail_van"
python3 "$CI/rcon.py" "forceload add -16 -16 80 32"
sleep 5
CMDS=("fill 0 $Y 0 79 $Y 0 minecraft:rail[shape=east_west]" "fill 0 $Y 8 79 $Y 8 minecraft:rail[shape=east_west]" "fill 0 $Y 12 79 $Y 12 minecraft:rail[shape=east_west]")
X=2
for s in $STOCK; do CMDS+=("summon zacs_ironhorse:$s $X.5 $Y 12.5"); X=$((X+3)); done
X=2
for b in "buffer_stop" "crossing_signal" "railway_signal" "crossing_gate" "station_stop_board" "whistle_post" "points_lever" "goods_loader" "goods_unloader" "coaling_stage" "tunnel_portal" "girder_bridge" "bridge_pier" "departure_board" "turntable" "platform_edge" "platform_lamp" "platform_bench" "station_clock"; do
  CMDS+=("setblock $X $Y 4 zacs_ironhorse:$b"); X=$((X+2))
done
# the rest of the blocks, in a row of their own
X=2
for b in "lever_frame" "mile_post" "gradient_post" "telegraph_pole" "platform_canopy" "canopy_column" "ticket_office_window" "milk_churns" "lineside_fence" "signal_box_nameboard"; do
  CMDS+=("setblock $X $Y 2 zacs_ironhorse:$b"); X=$((X+2))
done
# the luggage trolley holds items: they must still be there after the restart below
CMDS+=("setblock 60 $Y 6 zacs_ironhorse:luggage_trolley" "item replace block 60 $Y 6 container.0 with minecraft:coal 5")
CMDS+=("setblock 50 $Y 4 zacs_ironhorse:water_tower[half=lower]" "setblock 50 $((Y+1)) 4 zacs_ironhorse:water_tower[half=upper]")
python3 "$CI/rcon.py" "${CMDS[@]}"
# summon the engines once the track is in place, so they settle on the rails
sleep 2
python3 "$CI/rcon.py" "summon zacs_ironhorse:locomotive 2.5 $Y 0.5" "summon zacs_ironhorse:diesel_shunter 20.5 $Y 8.5"
sleep 2
python3 "$CI/rcon.py" \
  "data merge entity @e[type=zacs_ironhorse:locomotive,x=2,y=$Y,z=0,distance=..2,limit=1] {IronHorseAutomatic:1,IronHorseCruiseNotch:4,IronHorseFuel:24000,IronHorseHasHeading:1,IronHorseHeadingX:10000,IronHorseHeadingZ:0}" \
  "data merge entity @e[type=zacs_ironhorse:diesel_shunter,x=0,y=-62,z=8,dx=80,dy=4,dz=1,limit=1] {IronHorseAutomatic:1,IronHorseCruiseNotch:4,IronHorseFuel:24000,IronHorseHasHeading:1,IronHorseHeadingX:10000,IronHorseHeadingZ:0}"
sleep 20
python3 "$CI/rcon.py" \
  "data get entity @e[type=zacs_ironhorse:locomotive,x=0,y=-62,z=0,dx=80,dy=4,dz=1,limit=1] Pos" \
  "data get entity @e[type=zacs_ironhorse:diesel_shunter,x=0,y=-62,z=8,dx=80,dy=4,dz=1,limit=1] Pos" | tee rcon.out
for s in $STOCK; do python3 "$CI/rcon.py" "execute if entity @e[type=zacs_ironhorse:$s]" | tee -a rcon.out; done
# telegraph wires string themselves on a dedicated server too
python3 "$CI/rcon.py" "setblock 0 $((Y+2)) -6 zacs_ironhorse:telegraph_pole_top[axis=x]" "setblock 8 $((Y+2)) -6 zacs_ironhorse:telegraph_pole_top[axis=x]"
sleep 1
python3 "$CI/rcon.py" "execute if entity @e[type=block_display,tag=zacs_ironhorse.wire]" | tee wires.out
# the station name sign puts its name up on a dedicated server too
python3 "$CI/rcon.py" "setblock 20 $Y -6 zacs_ironhorse:station_name_sign[facing=south,half=lower]" "setblock 20 $((Y+1)) -6 zacs_ironhorse:station_name_sign[facing=south,half=upper]"
sleep 1
python3 "$CI/rcon.py" "execute if entity @e[type=text_display,tag=zacs_ironhorse.sign_text]" | tee sign.out
# chunk loading: an automatic train on a line well away from the forceloaded area,
# set going while its chunks are forceloaded, then left with no forceload and no players
# let the land load before laying track on it, or some of the rails can be lost
python3 "$CI/rcon.py" "forceload add 1000 32 1800 48"
sleep 15
python3 "$CI/rcon.py" "fill 1000 $Y 40 1799 $Y 40 minecraft:rail[shape=east_west]"
sleep 2
# lay any rails that went missing while the land was loading
python3 "$CI/rcon.py" "fill 1000 $Y 40 1799 $Y 40 minecraft:rail[shape=east_west] replace minecraft:air"
python3 "$CI/rcon.py" \
  "summon zacs_ironhorse:diesel_shunter 1002.5 $Y 40.5 {Tags:[\"far\"],IronHorseAutomatic:1,IronHorseCruiseNotch:4,IronHorseFuel:24000,IronHorseHasHeading:1,IronHorseHeadingX:10000,IronHorseHeadingZ:0}"
sleep 3
python3 "$CI/rcon.py" "forceload remove 1000 32 1800 48"
sleep 20
python3 "$CI/rcon.py" "data get entity @e[tag=far,limit=1] Pos" | tee far1.out
GAPS=(); for gx in $(seq 1000 1199); do GAPS+=("execute unless block $gx $Y 40 minecraft:rail"); done
python3 "$CI/rcon.py" "${GAPS[@]}" | grep -B1 "Test passed" | grep -oE "unless block [0-9]+" | sed 's/^/RAIL-GAP /' || true
python3 "$CI/rcon.py" "save-all flush" "stop" || true
wait || true
# restart: the train should be woken where it was and carry on
start_server server2.log
PID=$!
for i in $(seq 1 120); do
  grep -q "Done (" server2.log && break
  kill -0 $PID 2>/dev/null || break
  sleep 5
done
sleep 20
python3 "$CI/rcon.py" "data get entity @e[tag=far,limit=1] Pos" | tee far2.out
python3 "$CI/rcon.py" "data get block 60 $Y 6 Items" | tee trolley.out
python3 "$CI/rcon.py" "stop" || true
wait || true
cat server2.log >> server.log
