#!/bin/sh
# Local quality gate: build the CLI, run the test harness, check exit codes,
# determinism and the lite skill script. No network, no build tool download.
set -eu
cd "$(dirname "$0")/.."

# kotlinc and java must be on PATH. On a machine with IntelliJ IDEA they can come
# from its bundled runtime and Kotlin plugin (see docs/usage.md).
if ! command -v kotlinc >/dev/null 2>&1; then
  for ide in "/c/Program Files/JetBrains"/IntelliJ*; do
    if [ -x "$ide/plugins/Kotlin/kotlinc/bin/kotlinc" ]; then
      PATH="$ide/jbr/bin:$ide/plugins/Kotlin/kotlinc/bin:$PATH"
      JAVA_HOME="$ide/jbr"
      export PATH JAVA_HOME
    fi
  done
fi
command -v kotlinc >/dev/null 2>&1 || { echo "check: kotlinc not found" >&2; exit 2; }
command -v java >/dev/null 2>&1 || { echo "check: java not found" >&2; exit 2; }

mkdir -p build
echo "== build"
kotlinc src/main/kotlin -include-runtime -d build/ai-test-reviewer.jar 2>build/kotlinc-main.log || { cat build/kotlinc-main.log; exit 1; }
kotlinc src/main/kotlin src/test/kotlin/atr/tests/Harness.kt -include-runtime -d build/harness.jar 2>build/kotlinc-test.log || { cat build/kotlinc-test.log; exit 1; }

echo "== harness"
java -cp build/harness.jar atr.tests.HarnessKt

cli() { java -jar build/ai-test-reviewer.jar "$@"; }
fail() { echo "check: $1" >&2; exit 1; }

echo "== exit codes"
set +e
cli scan testdata/clean >/dev/null; [ $? -eq 0 ] || fail "clean fixtures should exit 0"
cli scan testdata/r01/pos >/dev/null; [ $? -eq 1 ] || fail "r01 positive should exit 1"
cli scan testdata/does-not-exist >/dev/null 2>&1; [ $? -eq 2 ] || fail "missing path should exit 2"
set -e

echo "== determinism"
cli scan --format json testdata >build/run1.json || true
cli scan --format json testdata >build/run2.json || true
cmp -s build/run1.json build/run2.json || fail "json output differs between runs"

echo "== lite skill"
lite=skill/ai-test-reviewer/scripts/scan.sh
sh -n "$lite"
set +e
sh "$lite" testdata/r01/pos >build/lite.txt; rc=$?
grep -q "R01" build/lite.txt && [ $rc -eq 1 ] || fail "lite scan should flag R01"
sh "$lite" testdata/r02/pos | grep -q "R02" || fail "lite scan should flag R02"
sh "$lite" testdata/r07/pos | grep -q "R07" || fail "lite scan should flag R07"
sh "$lite" testdata/go/pos | grep -q "R07" || fail "lite scan should flag Go t.Skip()"
sh "$lite" testdata/lite/pos | grep -q "R01" || fail "lite scan should flag TypeScript"
sh "$lite" testdata/clean testdata/lite/neg >/dev/null; [ $? -eq 0 ] || fail "lite scan should pass clean fixtures"
sh "$lite" testdata/does-not-exist >/dev/null 2>&1; [ $? -eq 2 ] || fail "lite scan missing path should exit 2"
set -e

echo "check: OK"
