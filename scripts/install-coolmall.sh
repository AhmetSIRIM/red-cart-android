#!/bin/bash
#
# Builds CoolMall, the app we compare ours with, and installs it on the connected device.
#
# Its source stays outside our repository. Only two things change: the shop's address, so that it sells the
# products of our product server, and the signing key, which its authors keep to themselves.

set -euo pipefail

version="v1.1.2"
source_folder="build/coolmall-${version}"

if [[ ! -d "${source_folder}" ]]; then
  git clone --quiet --depth 1 --branch "${version}" https://github.com/Joker-x-dev/CoolMallKotlin.git "${source_folder}"
fi

git -C "${source_folder}" checkout --quiet .
sed -i.original 's|https://mall.dusksnow.top/app/|http://127.0.0.1:8001/app/|' \
  "${source_folder}/build-logic/convention/src/main/kotlin/AndroidLibraryConventionPlugin.kt"
sed -i.original 's|signingConfigs\["common"\]|signingConfigs.getByName("debug")|' \
  "${source_folder}/app/build.gradle.kts"

./gradlew --project-dir "${source_folder}" :app:assembleProdRelease -x lintVitalProdRelease
"${ANDROID_HOME:?}/platform-tools/adb" install -r "${source_folder}"/app/build/outputs/apk/prod/release/app-prod-arm64-v8a-release.apk
