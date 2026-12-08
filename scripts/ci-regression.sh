#!/usr/bin/env bash
set -euo pipefail

: "${RUNNER_TEMP:?Run this script in GitHub Actions}"
cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

python3 scripts/check-login-source.py "$RUNNER_TEMP/allsafe-baseline" . \
    | tee evidence/login-source-check.json
bash scripts/build-smoke-apk.sh "$RUNNER_TEMP/allsafe-smoke.apk"

status=0
for phase in before after; do
    bash scripts/run-smoke.sh "$phase" "$RUNNER_TEMP/allsafe-$phase.apk" \
        "evidence/$phase" "$RUNNER_TEMP/allsafe-smoke.apk" || status=1
done
exit "$status"
