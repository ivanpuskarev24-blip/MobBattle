#!/bin/bash
# Starts the Forge dedicated server headless, waits for "Done", checks the log for mod errors, then stops it.
set -u
LOG=server-smoke.log
mkdir -p run
echo "eula=true" > run/eula.txt
printf 'online-mode=false\ngenerate-structures=false\nview-distance=4\nspawn-protection=0\nmax-tick-time=-1\n' > run/server.properties
rm -f "$LOG" server.fifo
mkfifo server.fifo
chmod +x gradlew
./gradlew --no-daemon runServer < server.fifo > "$LOG" 2>&1 &
GPID=$!
exec 3> server.fifo            # keep fifo open so the server does not see EOF
STATUS=timeout
for i in $(seq 1 120); do      # up to 10 minutes
  sleep 5
  if grep -q 'Done (' "$LOG"; then STATUS=started; break; fi
  if ! kill -0 "$GPID" 2>/dev/null; then STATUS=died; break; fi
done
if [ "$STATUS" = started ]; then
  sleep 20                     # let ticks run a bit (server ticks, mod tick handlers)
  echo "stop" >&3
  for i in $(seq 1 24); do kill -0 "$GPID" 2>/dev/null || break; sleep 5; done
fi
exec 3>&-
kill "$GPID" 2>/dev/null || true
echo "=== status: $STATUS ==="
grep -n -i 'mobbattle\|mob_battle' "$LOG" | head -20
echo "=== errors/exceptions ==="
grep -n -E 'ERROR|Exception|Caused by|FATAL' "$LOG" | head -40
if [ "$STATUS" != started ]; then echo "SERVER DID NOT START ($STATUS)"; tail -80 "$LOG"; exit 1; fi
if grep -E 'Exception|Caused by' "$LOG" | grep -qi 'mobbattle'; then echo "MOD EXCEPTION IN LOG"; exit 1; fi
if grep -E 'Mod loading has failed|ModLoadingException|Failed to load mod' "$LOG"; then echo "MOD LOADING FAILED"; exit 1; fi
echo "--- lines with 'Failed to load' (informational) ---"; grep -n 'Failed to load' "$LOG" | head -5
echo "SERVER SMOKE OK"
