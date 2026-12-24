#!/bin/bash
#
# Installs the NDK version that app/build.gradle.kts asks for.

set -euo pipefail

version="$(sed -nE 's/^ *ndkVersion = "([0-9.]+)"$/\1/p' app/build.gradle.kts)"
"${ANDROID_HOME:?}/cmdline-tools/latest/bin/sdkmanager" --install "ndk;${version:?}"
