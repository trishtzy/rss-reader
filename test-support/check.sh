#!/usr/bin/env bash
# Runs every automated check against one emulator.
# Usage: ANDROID_SERIAL=emulator-5554 FIXTURE_PORT=3210 test-support/check.sh
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_SERIAL:?Set ANDROID_SERIAL to the emulator to test on}"
export ANDROID_SERIAL FIXTURE_PORT="${FIXTURE_PORT:-3210}"

node --test test-support/*.test.mjs
# Start the fixture server unless one is already running on this port.
if ! curl -fs "http://127.0.0.1:$FIXTURE_PORT/health" >/dev/null; then
  node test-support/fixture-server.mjs &
  trap "kill $!" EXIT
fi
adb reverse tcp:3210 "tcp:$FIXTURE_PORT"
adb shell input keyevent KEYCODE_WAKEUP
adb shell wm dismiss-keyguard
./gradlew testDebugUnitTest lintDebug connectedDebugAndroidTest "$@"
