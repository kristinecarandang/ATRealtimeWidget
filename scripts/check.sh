#!/usr/bin/env bash
# Runs the project checks one at a time and stops at the first failure.
#
# Usage (from the project folder):
#   ./scripts/check.sh            # CI checks: detekt, unit tests, lint
#   ./scripts/check.sh --device   # also screen tests, reinstall and the Maestro tests
#                                 # (needs the emulator running or a phone plugged in)
set -euo pipefail
cd "$(dirname "$0")/.."

# Maestro's installer only adds it to new Terminal windows, so add it here too.
export PATH="$PATH:$HOME/.maestro/bin"

run() {
  echo
  echo "=== $* ==="
  if ! "$@"; then
    echo
    echo "FAILED: $*"
    exit 1
  fi
}

run ./gradlew detekt
run ./gradlew testDebugUnitTest
run ./gradlew lintDebug

if [[ "${1:-}" == "--device" ]]; then
  run ./gradlew connectedDebugAndroidTest
  run ./gradlew installDebug
  run maestro test .maestro/smoke.yaml
  run maestro test .maestro/offline.yaml
  run maestro test .maestro/search.yaml
fi

echo
echo "All checks passed."
