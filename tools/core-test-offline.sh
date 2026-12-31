#!/usr/bin/env bash
# Runs the :core tests with only the jars that ship inside a Gradle 8.x install (no downloads).
# Handy where Maven is unreachable. The real check is `./gradlew :core:test`.
set -euo pipefail
unset JAVA_TOOL_OPTIONS
cd "$(dirname "$0")/.."
G="${GRADLE_HOME:-/opt/gradle}/lib"
OUT="$(mktemp -d)"
CP=$(ls "$G"/kotlin-stdlib-2*.jar "$G"/junit-4*.jar "$G"/hamcrest-core-*.jar | paste -sd:)
KC=$(ls "$G"/kotlin-compiler-embeddable-*.jar "$G"/kotlin-stdlib-2*.jar "$G"/kotlin-script-runtime-*.jar "$G"/kotlin-reflect-*.jar "$G"/kotlinx-coroutines-core-jvm-*.jar "$G"/kotlin-daemon-embeddable-*.jar "$G"/annotations-*.jar "$G"/trove4j-*.jar 2>/dev/null | paste -sd:)
SRC="core/src/main/kotlin core/src/test/kotlin ${EXTRA_SRC:-}"
java -cp "$KC" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -cp "$CP" -d "$OUT" $SRC
cp -r core/src/main/resources/. "$OUT/" 2>/dev/null || true
CLASSES=$(cd "$OUT" && find . -name '*Test.class' | sed 's|^\./||;s|/|.|g;s|\.class$||')
[ -n "$CLASSES" ] || { echo "No tests found"; exit 1; }
java -cp "$OUT:$CP" org.junit.runner.JUnitCore $CLASSES
if [ -n "${RUN_MAIN:-}" ]; then java -Djava.awt.headless=true -cp "$OUT:$CP" "$RUN_MAIN" ${RUN_ARGS:-}; fi
