#!/usr/bin/env bash
# Type-check Java sources with plain javac against the project's compile classpath (no Gradle, safe to run in parallel).
# Usage: tools/dev/javac_check.sh path/to/A.java [path/to/B.java ...]
# Needs build/compile_classpath.txt (./gradlew writeCompileClasspath, run once by the integrator).
set -euo pipefail
cd "$(dirname "$0")/../.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -proc:none -nowarn -encoding UTF-8 --release 21 -d "$out" \
  -cp "$(cat build/compile_classpath.txt)" \
  -sourcepath src/main/java:src/gametest/java -implicit:none "$@" 2>&1 | grep -v "^Note:" || true
