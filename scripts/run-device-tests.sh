#!/bin/bash
#
# Runs one part of the device tests on an emulator that Gradle creates, on a computer without a graphics card.
#
# Usage: scripts/run-device-tests.sh <device> <part, counted from 0> <number of parts>

set -euo pipefail

arguments=(
  # The emulator draws with the processor, only a few frames a second. The tests wait longer for that, and stutter
  # cannot be measured.
  -Pandroid.testoptions.manageddevices.emulator.gpu=swiftshader_indirect
  -Ppatience=6
  -Pskip=FrameBenchmark
  -Pandroid.testInstrumentationRunnerArguments.listener=com.redcart.android.devicetests.QuarterPixels
  -Pandroid.testInstrumentationRunnerArguments.shardIndex="$2"
  -Pandroid.testInstrumentationRunnerArguments.numShards="$3"
)
./gradlew ":device-tests:$1DeviceTestAndroidTest" "${arguments[@]}"

# Gradle reports a success even when the app could not be installed.
scripts/check-device-tests-ran.sh "$1"
