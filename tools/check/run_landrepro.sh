#!/usr/bin/env bash
# Landing-shake reproduction (hotfix 0.5.1): dedicated dev server + latency proxy + scripted dev client.
#   tools/check/run_landrepro.sh <label> [delay_ms] [jitter_ms] [scenarios]
# Logs are copied to build/landrepro-results/<label>/. Everything is stopped at the end.
set -u
cd "$(dirname "$0")/../.."
LABEL=${1:-run}; DELAY=${2:-100}; JITTER=${3:-40}; SCEN=${4:-hover,open,fast,turn,pad,shift,moon,orbit}
OUT=build/landrepro-results/$LABEL
mkdir -p "$OUT" build/landrepro build/landreproclient
echo "$SCEN" > build/landreproclient/scenarios.txt
if [ "${UNBIND:-0}" = 1 ]; then touch build/landreproclient/unbind-advancements; else rm -f build/landreproclient/unbind-advancements; fi
rm -f build/landrepro/logs/latest.log build/landreproclient/logs/latest.log
timeout 3000 ./gradlew runLandreproServer --max-workers=2 > "$OUT/server-gradle.log" 2>&1 &
SERVER=$!
until grep -q "Done (" build/landrepro/logs/latest.log 2>/dev/null; do
  sleep 3
  kill -0 $SERVER 2>/dev/null || { echo "server died"; exit 1; }
done
python3 tools/check/latency_proxy.py --listen 25782 --target 25781 --delay "$DELAY" --jitter "$JITTER" > "$OUT/proxy.log" 2>&1 &
PROXY=$!
timeout 2700 xvfb-run -a ./gradlew runLandreproClient --max-workers=2 \
  -Dorg.gradle.jvmargs=-Xmx1G > "$OUT/client-gradle.log" 2>&1 &
CLIENT=$!
wait $CLIENT
kill $PROXY 2>/dev/null
pkill -f "agent-ac37a5815b1af2b95.*fabric.dli.env=server" 2>/dev/null
wait $SERVER 2>/dev/null
cp build/landrepro/logs/latest.log "$OUT/server.log"
cp build/landreproclient/logs/latest.log "$OUT/client.log"
mkdir -p "$OUT/shots"; mv build/landreproclient/screenshots/landrepro_* "$OUT/shots/" 2>/dev/null
grep "\[landsum\]" "$OUT/client.log"
grep -c "moved too quickly\|moved wrongly" "$OUT/server.log"
echo "finished $LABEL"
