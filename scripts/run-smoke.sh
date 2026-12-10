#!/usr/bin/env bash
set -euo pipefail

case "$#:${1:-}" in
    4:before|5:after) ;;
    *)
        echo "Usage: $0 <before|after> <app.apk> <evidence-dir> <smoke.apk> [helper.apk required for after]" >&2
        exit 2
        ;;
esac

phase=$1
app_apk=$2
evidence=$3
smoke_apk=$4
helper_apk=${5:-}
package=infosecadventures.allsafe
instrumentation=edu.sitcn.allsafecheck/infosecadventures.allsafe.ci.SmokeInstrumentation
helper_instrumentation=edu.sitcn.allsafeprovidercheck/.ProviderAccessInstrumentation
legacy_username=ci_course_user
legacy_password=ci_course_password
log_first=ci_course_log_sample
log_repeat=ci_course_log_repeat
failed=0

mkdir -p -- "$evidence"
printf 'check\tstatus\n' > "$evidence/results.tsv"
record() {
    printf '%s\t%s\n' "$1" "$2" | tee -a "$evidence/results.tsv"
    if [[ $2 != pass ]]; then
        failed=1
    fi
}

adb wait-for-device
adb shell id | tee "$evidence/shell-identity.txt"
[[ $(adb shell id -u | tr -d '\r') == 2000 ]]
adb shell getprop ro.build.version.sdk | tee "$evidence/android-api.txt"
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell svc data disable
adb shell settings get global airplane_mode_on | tee "$evidence/airplane-mode.txt"
[[ $(tr -d '\r' < "$evidence/airplane-mode.txt") == 1 ]]
adb install -r "$app_apk" | tee "$evidence/app-install.txt"
adb install -r "$smoke_apk" | tee "$evidence/instrumentation-install.txt"

run_instrumentation() {
    local scenario=$1
    local trace="$evidence/${scenario}-instrumentation.txt"
    shift
    if adb shell am instrument -w -r "$@" | tr -d '\r' | tee "$trace" \
        && grep -Fxq "INSTRUMENTATION_RESULT: result=PASS $scenario" "$trace"; then
        record "$scenario" pass
    else
        record "$scenario" fail
    fi
}

run_scenario() {
    local scenario=$1
    adb shell am force-stop "$package"
    run_instrumentation "$scenario" -e phase "$phase" -e scenario "$scenario" "$instrumentation"
}

snapshot_preferences() {
    local snapshot=$1
    local file="$evidence/$snapshot"
    if ! adb exec-out run-as "$package" cat shared_prefs/user.xml > "$file"; then
        record "$snapshot" fail
        return
    fi
    if python3 - "$phase" "$file" "$legacy_username" "$legacy_password" <<'PYTHON'
import sys
from xml.etree import ElementTree

phase, path, username, password = sys.argv[1:]
data = open(path, encoding="utf-8").read()
settings = {element.attrib["name"]: element.text for element in ElementTree.fromstring(data)}
if settings.get("ci_unrelated_setting") != "preserved_ci_value":
    raise SystemExit("The unrelated dummy setting was not preserved")
if phase == "before":
    if settings.get("username") != username or settings.get("password") != password:
        raise SystemExit("Expected the baseline's two clear-text dummy values")
elif "username" in settings or "password" in settings or username in data or password in data:
    raise SystemExit("The updated preferences contain a credential key or dummy value")
PYTHON
    then
        record "$snapshot" pass
    else
        record "$snapshot" fail
    fi
}

if [[ $phase == after ]]; then
    run_scenario migration
    snapshot_preferences user-after-migration.xml
fi

clear_attempt=1
until adb logcat -c 2>&1 | tee -a "$evidence/logcat-clear.txt"; do
    if (( clear_attempt == 5 )); then
        echo 'Could not clear Logcat before submitting the dummy values.' >&2
        exit 1
    fi
    sleep 2
    (( clear_attempt += 1 ))
done
run_scenario logging
adb logcat -d -v threadtime > "$evidence/logcat-after-submit.txt"
log_present=0
if grep -Fq -- "$log_first" "$evidence/logcat-after-submit.txt" \
    && grep -Fq -- "$log_repeat" "$evidence/logcat-after-submit.txt"; then
    log_present=2
elif grep -Fq -e "$log_first" -e "$log_repeat" "$evidence/logcat-after-submit.txt"; then
    log_present=1
fi
if [[ ( $phase == before && $log_present == 2 ) || ( $phase == after && $log_present == 0 ) ]]; then
    record logcat-sample pass
else
    record logcat-sample fail
fi

run_scenario preferences
snapshot_preferences user-after-form.xml
run_scenario login
run_scenario provider
if [[ $phase == after ]]; then
    run_scenario login-bound-arguments
    run_scenario webview
    run_scenario additional-components
    run_scenario cryptography
    if adb install -r "$helper_apk" | tee "$evidence/helper-install.txt"; then
        run_instrumentation provider-cross-uid "$helper_instrumentation"
    else
        record provider-cross-uid fail
    fi
fi

adb shell input keyevent KEYCODE_HOME
sleep 1
adb exec-out screencap -p > "$evidence/emulator-launcher.png"
cat > "$evidence/screenshots.txt" <<'TEXT'
emulator-launcher.png shows the Android CI emulator launcher after the checks.
The app window is protected by FLAG_SECURE.
Use the instrumentation and file evidence for the check results.
TEXT
exit "$failed"
