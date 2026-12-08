#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
    echo "Usage: $0 <smoke-apk-path>" >&2
    exit 2
fi

project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Android SDK path is required}}
tools="$sdk/build-tools/35.0.0"
android_jar="$sdk/platforms/android-35/android.jar"
debug_keystore="${ALLSAFE_DEBUG_KEYSTORE:-$HOME/.android/debug.keystore}"
temporary_dir=$(mktemp -d)
trap 'rm -rf -- "$temporary_dir"' EXIT

mkdir -p -- "$temporary_dir/classes" "$temporary_dir/dex" "$(dirname -- "$1")"
javac --release 8 -classpath "$android_jar" -d "$temporary_dir/classes" "$project_dir"/ci/smoke/*.java
jar --create --file "$temporary_dir/classes.jar" -C "$temporary_dir/classes" .
"$tools/d8" --min-api 33 --lib "$android_jar" --output "$temporary_dir/dex" "$temporary_dir/classes.jar"
"$tools/aapt2" link --manifest "$project_dir/ci/smoke/AndroidManifest.xml" \
    -I "$android_jar" -o "$temporary_dir/unsigned.apk"
zip -q -j "$temporary_dir/unsigned.apk" "$temporary_dir/dex/classes.dex"
"$tools/zipalign" -p -f 4 "$temporary_dir/unsigned.apk" "$temporary_dir/aligned.apk"
"$tools/apksigner" sign --ks "$debug_keystore" --ks-key-alias androiddebugkey \
    --ks-pass pass:android --key-pass pass:android --out "$1" "$temporary_dir/aligned.apk"
"$tools/apksigner" verify "$1"
