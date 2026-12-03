#!/usr/bin/env bash
# Build the ScoobyTools release APK, run the unit tests, check it's signed with the expected key, and keep a copy.
# Usage: ./build.sh   Asks for the keystore password (or reads SCOOBY_KEYSTORE_PASSWORD); it is never stored.
#                     Needs keystore.properties (gitignored) with storeFile and keyAlias only.
set -euo pipefail
cd "$(dirname "$0")"

# SHA-256 of the ScoobyTools signing certificate (public; created 3 Dec 2026).
EXPECTED_CERT="d139c2591a3afa0b24d517d07b379f4adb64c5dfb9a78322fd4fb18a067598d7"

export JAVA_HOME="${JAVA_HOME:-$(brew --prefix openjdk@17)/libexec/openjdk.jdk/Contents/Home}"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
[ -r keystore.properties ] || { echo "keystore.properties missing: the build would be unsigned" >&2; exit 1; }
if [ -z "${SCOOBY_KEYSTORE_PASSWORD:-}" ]; then
    [ -t 0 ] || { echo "Set SCOOBY_KEYSTORE_PASSWORD or run in a terminal" >&2; exit 1; }
    read -rsp "Keystore password: " SCOOBY_KEYSTORE_PASSWORD; echo
fi
export SCOOBY_KEYSTORE_PASSWORD

./gradlew --quiet :app:testDebugUnitTest :app:assembleRelease

apk=app/build/outputs/apk/release/app-release.apk
apksigner=$(ls -d "$ANDROID_HOME"/build-tools/*/apksigner | sort -V | tail -1)
cert=$("$apksigner" verify --print-certs "$apk" | awk -F': ' '/certificate SHA-256 digest/{print $NF; exit}')
[ "$cert" = "$EXPECTED_CERT" ] || { echo "Wrong signer: $cert (expected $EXPECTED_CERT)" >&2; exit 1; }

mkdir -p builds
out="builds/ScoobyTools-$(git describe --tags --always --dirty).apk"
cp "$apk" "$out"
echo "APK:     $out"
echo "Size:    $(du -h "$out" | cut -f1)"
echo "SHA-256: $(shasum -a 256 "$out" | cut -d' ' -f1)"
echo "Signer:  OK (ScoobyTools key)"
