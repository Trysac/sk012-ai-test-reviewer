#!/bin/sh
# scan.sh: quick review of AI-written tests in any language, no build needed.
# Usage: sh scan.sh <path> [path...]
# Checks SK012-R01 (test without assertion), SK012-R02 (tautological assertion)
# and SK012-R07 (skipped test without a reason) in Kotlin, Java, Go, TS and JS tests.
# Output: one line per finding, "file:line: rule severity message", sorted.
# Exit codes: 0 no findings, 1 findings, 2 usage or unreadable path.
set -eu
if [ "$#" -eq 0 ]; then
  echo "usage: sh scan.sh <path> [path...]" >&2
  exit 2
fi
here=$(dirname "$0")
list=$(mktemp)
trap 'rm -f "$list"' EXIT HUP INT TERM
for p in "$@"; do
  if [ ! -e "$p" ] || [ ! -r "$p" ]; then
    echo "error: cannot read $p" >&2
    exit 2
  fi
  if [ -d "$p" ]; then
    find "$p" -mindepth 1 -type d \( -name vendor -o -name node_modules -o -name build -o -name out \
      -o -name target -o -name dist -o -name testdata -o -name '.*' \) -prune -o -type f \( \
      -name '*Test.kt' -o -name '*Tests.kt' -o -name '*Spec.kt' -o -name '*IT.kt' \
      -o -name '*Test.java' -o -name '*Tests.java' -o -name '*IT.java' -o -name '*_test.go' \
      -o -name '*.test.ts' -o -name '*.spec.ts' -o -name '*.test.js' -o -name '*.spec.js' \
      -o -name '*.test.tsx' -o -name '*.test.jsx' \) -print >> "$list"
  else
    printf '%s\n' "$p" >> "$list"
  fi
done
files=$(LC_ALL=C sort -u "$list")
if [ -z "$files" ]; then
  exit 0
fi
out=$(printf '%s\n' "$files" | tr '\n' '\0' | xargs -0 awk -f "$here/scan.awk" | LC_ALL=C sort -t: -k1,1 -k2,2n -k3,3)
if [ -n "$out" ]; then
  printf '%s\n' "$out"
  exit 1
fi
exit 0
