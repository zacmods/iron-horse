#!/usr/bin/env bash
# Checks the files server_test.sh wrote in the current folder. Exits 1 if anything failed.
set -u
echo "---- server log: warnings and errors ----"
grep -E "/(WARN|ERROR)\]|Exception|at com\.zacmods" server.log | grep -v "Can't keep up" | head -80 || true
echo "---- console replies ----"
cat rcon.out || true
echo "---- checks ----"
fail=0
if grep -q "Iron Horse loaded on" server.log; then echo "PASS $(grep -o "Iron Horse loaded on [A-Za-z]*" server.log | head -1)"; else echo "FAIL the mod did not start"; fail=1; fi
# 1.20.1 logs "No data fixer registered" for every modded entity type when it runs from a
# development setup (vanilla only checks that in development), so that line doesn't count.
if grep -E "Exception|/ERROR\]" server.log | grep -qv "No data fixer registered for zacs_ironhorse:"; then echo "FAIL errors in the server log"; fail=1; fi
# A development run uses Mojang's names, so it needs no refmap; Forge's Mixin says so in a warning.
# DEV_RUN=1 lets that warning through. A real server must read the refmap.
IGNORE='^$'
[ "${DEV_RUN:-0}" = 1 ] && IGNORE="Reference map 'zacs_ironhorse.refmap.json'"
if grep -iE "WARN\].*zacs_ironhorse" server.log | grep -qvE "$IGNORE"; then echo "FAIL warnings about the mod"; fail=1; fi
n=$(grep -c "Test passed" rcon.out || true); echo "vehicle types present: $n of 14"; [ "$n" -ge 14 ] || fail=1
x1=$(grep -A1 "locomotive,x=0,y=-62,z=0" rcon.out | grep -oE "\[[-0-9.]+d" | head -1 | tr -d '[d'); x2=$(grep -A1 "diesel_shunter,x=0,y=-62,z=8" rcon.out | grep -oE "\[[-0-9.]+d" | head -1 | tr -d '[d')
echo "steam engine x=$x1 (started 2.5), diesel x=$x2 (started 20.5)"
python3 -c "import sys; a,b=float('$x1' or 0),float('$x2' or 0); sys.exit(0 if a>10 and b>28 else 1)" && echo "PASS trains ran on the dedicated server" || { echo "FAIL trains did not run"; fail=1; }
if grep -qi "count: 3" wires.out; then echo "PASS telegraph wires strung on the dedicated server"; else echo "FAIL telegraph wires"; cat wires.out || true; fail=1; fi
if grep -q "minecraft:coal" trolley.out && grep -q "Count: 5b" trolley.out; then echo "PASS the luggage trolley kept its items over a restart"; else echo "FAIL luggage trolley contents"; cat trolley.out || true; fail=1; fi
if grep -qi "count: 2" sign.out; then echo "PASS station name sign text shown on the dedicated server"; else echo "FAIL station name sign"; cat sign.out || true; fail=1; fi
f1=$(grep -oE "\[[-0-9.]+d" far1.out | head -1 | tr -d '[d'); f2=$(grep -oE "\[[-0-9.]+d" far2.out | head -1 | tr -d '[d')
echo "far train: x=$f1 after 20 s alone (started 1002.5), x=$f2 after a restart"
python3 -c "import sys; a,b=float('$f1' or 0),float('$f2' or 0); sys.exit(0 if a>1040 else 1)" && echo "PASS an automatic train runs with no players and no forceload" || { echo "FAIL far train did not keep running"; fail=1; }
python3 -c "import sys; a,b=float('$f1' or 0),float('$f2' or 0); sys.exit(0 if b>a+20 else 1)" && echo "PASS the train carries on after a server restart" || { echo "FAIL far train did not carry on after restart"; fail=1; }
[ $fail -eq 0 ] && echo "SERVER CHECKS PASSED"
exit $fail
