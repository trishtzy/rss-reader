#!/usr/bin/env bash
# Runs every automated check against one emulator.
# Usage: ANDROID_SERIAL=emulator-5554 FIXTURE_PORT=3210 test-support/check.sh
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_SERIAL:?Set ANDROID_SERIAL to the emulator to test on}"
export ANDROID_SERIAL FIXTURE_PORT="${FIXTURE_PORT:-3210}"

node --test test-support/*.test.mjs
# Start the fixture server unless one is already running on this port.
health() { curl -fs -m 3 "http://127.0.0.1:$FIXTURE_PORT/health" >/dev/null; }
if ! health; then
  node test-support/fixture-server.mjs &
  trap "kill $! 2>/dev/null" EXIT
  sleep 1
  health || { echo "The fixture server can't use port $FIXTURE_PORT. Set FIXTURE_PORT to a free one." >&2; exit 1; }
fi
adb reverse tcp:3210 "tcp:$FIXTURE_PORT"
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
./gradlew testDebugUnitTest lintDebug connectedDebugAndroidTest "$@"
