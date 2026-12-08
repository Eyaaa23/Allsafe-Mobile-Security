#!/usr/bin/env bash
set -euo pipefail

: "${RUNNER_TEMP:?Run this script in GitHub Actions}"
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

python3 scripts/check-login-source.py "$RUNNER_TEMP/allsafe-baseline" . \
    | tee evidence/login-source-check.json
bash scripts/build-smoke-apk.sh "$RUNNER_TEMP/allsafe-smoke.apk"
bash scripts/build-smoke-apk.sh "$RUNNER_TEMP/allsafe-helper.apk" provider-access

sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Android SDK path is required}}
apksigner="$sdk/build-tools/35.0.0/apksigner"
for phase in before after smoke helper; do
    "$apksigner" verify --print-certs "$RUNNER_TEMP/allsafe-$phase.apk" \
        > "evidence/$phase-signing.txt"
done
signing_digest='Signer #1 certificate SHA-256 digest:'
smoke_digest=$(grep -F "$signing_digest" evidence/smoke-signing.txt)
for phase in before after; do
    if ! grep -Fxq "$smoke_digest" "evidence/$phase-signing.txt"; then
        echo "The $phase APK signing certificate differs from the smoke APK certificate." >&2
        exit 1
    fi
done
if grep -Fxq "$smoke_digest" evidence/helper-signing.txt; then
    echo 'The independent helper must have a different signing certificate.' >&2
    exit 1
fi

status=0
bash scripts/run-smoke.sh before "$RUNNER_TEMP/allsafe-before.apk" \
    evidence/before "$RUNNER_TEMP/allsafe-smoke.apk" || status=1
bash scripts/run-smoke.sh after "$RUNNER_TEMP/allsafe-after.apk" \
    evidence/after "$RUNNER_TEMP/allsafe-smoke.apk" "$RUNNER_TEMP/allsafe-helper.apk" || status=1
exit "$status"
