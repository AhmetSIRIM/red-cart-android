#!/bin/bash
#
# Fails when no test ran on a device that Gradle manages. Gradle itself reports a success when the app could not even
# be installed there.
#
# Usage: scripts/check-device-tests-ran.sh <device>

set -euo pipefail

results="device-tests/build/outputs/androidTest-results/managedDevice"

if [[ ! -d "${results}" ]] \
  || ! grep --recursive --quiet --include="TEST-$1.xml" '<testcase ' "${results}"; then
  echo "No test ran on $1." >&2
  exit 1
fi
