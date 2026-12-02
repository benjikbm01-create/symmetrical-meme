#!/usr/bin/env bash
# Captures the java command line of a Loom dev run (./gradlew <task>) into <out>.cmd/<out>.cwd and stops it, so the
# same JVM can be started again without Gradle (a shared machine's `gradlew --stop` then cannot kill it).
#   tools/check/capture_run.sh runSelftest7h phase7h build/selftest7h-java
set -u
cd "$(dirname "$0")/../.."
TASK=$1; MARK=$2; OUT=$3
ROOT=$(pwd)
timeout 900 ./gradlew "$TASK" --max-workers=2 -q > "$OUT.gradle.log" 2>&1 &
G=$!
for i in $(seq 1 400); do
  for p in $(pgrep java); do
    if tr '\0' ' ' < /proc/$p/cmdline 2>/dev/null | grep -q -- "$MARK" && [ "$(readlink /proc/$p/cwd)" != "" ] \
       && readlink /proc/$p/cwd | grep -q "^$ROOT/"; then
      tr '\0' '\n' < /proc/$p/cmdline > "$OUT.cmd"
      readlink /proc/$p/cwd > "$OUT.cwd"
      kill $p; sleep 2; kill $G 2>/dev/null
      echo "captured $p ($(wc -l < "$OUT.cmd") args) in $(cat "$OUT.cwd")"
      exit 0
    fi
  done
  sleep 1
done
kill $G 2>/dev/null
echo "not found"; exit 1
