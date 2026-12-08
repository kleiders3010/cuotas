#!/usr/bin/env bash
# Builds, tests and signs Cuotas's release APK + Play bundle into dist/, then runs the launch test on the running emulator.
# Usage: bash scripts/release-build.sh <version>
set -e
V="${1:?version}"
Q=C:/AI/Projects/Programs/Cuotas
cd "$Q/app"
python C:/Users/uri_l/MachineQueue/heavy.py "Cuotas: gradle assembleRelease" -- "$Q/app/gradlew.bat" -q -p "$Q/app" :android:testDebugUnitTest :android:assembleRelease :android:bundleRelease
mkdir -p "$Q/dist"
powershell -File "$Q/scripts/sign-release.ps1" "$Q/app/android/build/outputs/apk/release/android-release-unsigned.apk" "$Q/dist/Cuotas-$V.apk"
powershell -File "$Q/scripts/sign-bundle.ps1" "$Q/app/android/build/outputs/bundle/release/android-release.aab" "$Q/dist/cuotas-$V-play.aab"
bash C:/AI/Projects/Programs/SelfSustainment/tools/launch_test_any.sh "$Q/dist/Cuotas-$V.apk" com.jurisgames.cuotas
sha256sum "$Q/dist/Cuotas-$V.apk"
