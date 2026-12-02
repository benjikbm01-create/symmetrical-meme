#!/usr/bin/env bash
# Landing-shake check with PRODUCTION builds (hotfix 0.5.1): the release JAR + Fabric API + the remapped repro harness
# (build/libs/starhaven-<version>-landrepro.jar) on a real Fabric dedicated server (fabric-server-launch.jar, nogui)
# in build/landreproprod-server (copy libraries/, versions/, fabric-server-launch.jar, server.properties, eula.txt there
# first), the latency proxy, and the production client (prodClientLandrepro).
#   tools/check/run_landrepro_prod.sh <label> [delay_ms] [jitter_ms] [scenarios]
set -u
cd "$(dirname "$0")/../.."
LABEL=${1:-prod}; DELAY=${2:-100}; JITTER=${3:-40}; SCEN=${4:-hover,open,fast,turn,pad,shift,moon,orbit}
VERSION=$(grep '^mod_version=' gradle.properties | cut -d= -f2)
OUT=build/landrepro-results/$LABEL
SRV=build/landreproprod-server
CLI=build/landreproprod-client
mkdir -p "$OUT" "$SRV/mods" "$CLI"
rm -f "$SRV"/mods/starhaven-*.jar
cp "build/libs/starhaven-$VERSION.jar" "build/libs/starhaven-$VERSION-landrepro.jar" build/compat/fabric-api.jar "$SRV/mods/"
echo "$SCEN" > "$CLI/scenarios.txt"
# no first-run accessibility screen, no multiplayer warning (it would block the scripted join)
[ -f "$CLI/options.txt" ] || printf 'version:3955\nonboardAccessibility:false\nskipMultiplayerWarning:true\njoinedFirstServer:true\npauseOnLostFocus:false\nrenderDistance:6\nsoundCategory_master:0.0\ntutorialStep:none\n' > "$CLI/options.txt"
rm -f "$CLI/unbind-advancements" "$SRV/logs/latest.log" "$CLI/logs/latest.log"
[ -f "$SRV/landrepro-server-launch.jar" ] || cp "$SRV/fabric-server-launch.jar" "$SRV/landrepro-server-launch.jar"   # own name: other jobs on a shared machine stop servers by the launcher name
(cd "$SRV" && timeout 3000 java -Xmx1200M -Dstarhaven.landrepro=server -jar landrepro-server-launch.jar nogui > server-console.log 2>&1) &
SERVER=$!
until grep -q "Done (" "$SRV/logs/latest.log" 2>/dev/null; do
  sleep 3
  kill -0 $SERVER 2>/dev/null || { echo "server died"; exit 1; }
done
python3 tools/check/latency_proxy.py --listen 25782 --target 25781 --delay "$DELAY" --jitter "$JITTER" > "$OUT/proxy.log" 2>&1 &
PROXY=$!
timeout 2700 xvfb-run -a ./gradlew prodClientLandrepro --max-workers=2 > "$OUT/client-gradle.log" 2>&1
kill $PROXY 2>/dev/null
pkill -f "landrepro=server -jar landrepro-server-launch.jar" 2>/dev/null
wait $SERVER 2>/dev/null
cp "$SRV/logs/latest.log" "$OUT/server.log"
cp "$CLI/logs/latest.log" "$OUT/client.log"
mkdir -p "$OUT/shots"; mv "$CLI"/screenshots/landrepro_* "$OUT/shots/" 2>/dev/null
grep "Loading .* mods\|starhaven " "$OUT/client.log" | head -3
grep "\[landsum\]" "$OUT/client.log"
grep -c "moved too quickly\|moved wrongly" "$OUT/server.log"
echo "finished $LABEL"
