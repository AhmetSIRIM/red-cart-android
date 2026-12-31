#!/bin/bash
#
# Runs one group of the device tests on an emulator that Gradle creates, on a computer without a graphics card.
#
# Usage: scripts/run-device-tests.sh <device> <accessibility | account | lifecycle-and-loading | shopping-and-rest>

set -euo pipefail

accessibility="Accessibility"
account="Me"
lifecycle_and_loading="Lifecycle,Loading,DataRobustness"

# The emulator is too slow to measure stutter.
skipped="FrameBenchmark"

case "$2" in
  accessibility) tests="-Ptest=${accessibility}" ;;
  account) tests="-Ptest=${account}" ;;
  lifecycle-and-loading) tests="-Ptest=${lifecycle_and_loading}" ;;
  # Everything that no other group has, so that a new test class always runs.
  shopping-and-rest) tests="-Pskip=${skipped},${accessibility},${account},${lifecycle_and_loading}" ;;
  *)
    echo "There is no group of tests named $2." >&2
    exit 1
    ;;
esac

arguments=(
  # The emulator draws with the processor, only a few frames a second. The tests wait longer for that.
  -Pandroid.testoptions.manageddevices.emulator.gpu=swiftshader_indirect
  -Ppatience=6
  "${tests}"
  -Pandroid.testInstrumentationRunnerArguments.listener=com.redcart.android.devicetests.QuarterPixels
)
./gradlew ":device-tests:$1DeviceTestAndroidTest" "${arguments[@]}"

# Gradle reports a success even when the app could not be installed.
scripts/check-device-tests-ran.sh "$1"
