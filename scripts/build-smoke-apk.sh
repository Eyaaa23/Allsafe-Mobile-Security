#!/usr/bin/env bash
set -euo pipefail

if [[ $# -lt 1 || $# -gt 2 || ( $# -eq 2 && $2 != provider-access ) ]]; then
    echo "Usage: $0 <test-apk-path> [provider-access]" >&2
    exit 2
fi

project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Android SDK path is required}}
tools="$sdk/build-tools/35.0.0"
android_jar="$sdk/platforms/android-35/android.jar"
sources="$project_dir/tests/smoke"
debug_keystore="${ALLSAFE_DEBUG_KEYSTORE:-$HOME/.android/debug.keystore}"
if [[ $# -eq 2 ]]; then
    sources="$project_dir/tests/provider-access"
    debug_keystore="${ALLSAFE_HELPER_KEYSTORE:?A separate helper signing key is required}"
fi
temporary_dir=$(mktemp -d)
trap 'rm -rf -- "$temporary_dir"' EXIT

mkdir -p -- "$temporary_dir/classes" "$temporary_dir/dex" "$(dirname -- "$1")"
javac --release 8 -classpath "$android_jar" -d "$temporary_dir/classes" "$sources"/*.java
jar --create --file "$temporary_dir/classes.jar" -C "$temporary_dir/classes" .
"$tools/d8" --min-api 33 --lib "$android_jar" --output "$temporary_dir/dex" "$temporary_dir/classes.jar"
"$tools/aapt2" link --manifest "$sources/AndroidManifest.xml" \
    -I "$android_jar" -o "$temporary_dir/unsigned.apk"
zip -q -j "$temporary_dir/unsigned.apk" "$temporary_dir/dex/classes.dex"
"$tools/zipalign" -p -f 4 "$temporary_dir/unsigned.apk" "$temporary_dir/aligned.apk"
"$tools/apksigner" sign --ks "$debug_keystore" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --out "$1" "$temporary_dir/aligned.apk"
"$tools/apksigner" verify "$1"
