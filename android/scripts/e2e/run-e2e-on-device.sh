#!/usr/bin/env bash
# On-device E2E suite: the real debug app, a real Google account and the local Supabase, on ONE pinned device.
#
#   ANDROID_SERIAL=<serial> android/scripts/e2e/run-e2e-on-device.sh [--only <Class|Class#method|JourneyClass>]
#
# Reads E2E_GOOGLE_ACCOUNT from the environment or android/local.properties and never prints it (<account>).
# The app must be signed out; the run ends signed out with auth.sessions back at its baseline. Never use
# connected* for these tests: it uninstalls the app (wiping its data) on every attached device.
set -euo pipefail

: "${ANDROID_SERIAL:?Set ANDROID_SERIAL to the device serial (adb devices); the script never picks a device}"
export ANDROID_SERIAL # gradle install tasks below must only reach this device
ANDROID_DIR="$(cd "$(dirname "$0")/../.." && pwd)"
APP_ID=com.thanhdnv.saa
E2E_PKG="$APP_ID.e2e"
RUNNER="$APP_ID.test/androidx.test.runner.AndroidJUnitRunner"
HEALTH_URL="http://127.0.0.1:54321/auth/v1/health"
DB_CONTAINER="${SUPABASE_DB_CONTAINER:-supabase_db_backend}"
DATASTORE=files/datastore/settings.preferences_pb
DEVICE_ARTIFACTS=/data/local/tmp/saa-e2e
ART="$ANDROID_DIR/app/build/e2e/$(date -u +%Y%m%dT%H%M%SZ)"
ONLY=""
case "$#:${1:-}" in
  0:) ;;
  2:--only) ONLY="$2"; [ -n "$ONLY" ] || { echo "--only needs a test class, Class#method or a journey class" >&2; exit 2; } ;;
  *) echo "usage: $0 [--only <Class|Class#method|JourneyClass>]" >&2; exit 2 ;;
esac

export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
export PATH="$ANDROID_HOME/platform-tools:$PATH:/Applications/OrbStack.app/Contents/MacOS/xbin"

# F-1: the pinned test counts. An OK line with any other count is a FAIL, and each class's @Test (or @E2EJourneyStep)
# count in source must match, so a test added or dropped without bumping the pin stops the run before it touches the device.
pinned_tests() {
  case "$1" in
    SignInE2ETest) echo 3 ;;
    LogoutE2ETest) echo 1 ;;
    HomeContentE2ETest) echo 4 ;;
    OfflineColdStartJourney) echo 3 ;; # journey steps, one am instrument each
    RevokedSessionJourney) echo 2 ;;
    LanguageJourney) echo 2 ;;
    AwardsE2ETest) echo 3 ;;
    KudosE2ETest) echo 4 ;;
    KudoDetailE2ETest) echo 2 ;; # F005 phase 08: Kudo detail from the tab and All Kudos, images, viewer, back
    ColdStartSessionJourney) echo 2 ;; # journey steps: a cold start with a stored session (C-1)
    *) die "no pinned test count for $1" ;;
  esac
}
E2E_TEST_DIR="$ANDROID_DIR/app/src/androidTest/java/com/thanhdnv/saa/e2e"
verify_pins() {
  local cls file found
  for cls in SignInE2ETest LogoutE2ETest HomeContentE2ETest AwardsE2ETest KudosE2ETest KudoDetailE2ETest OfflineColdStartJourney RevokedSessionJourney LanguageJourney ColdStartSessionJourney; do
    file="$E2E_TEST_DIR/$cls.kt"
    case "$cls" in *Journey) found="$(grep -c '@E2EJourneyStep' "$file" || true)" ;; *) found="$(grep -c '^    @Test' "$file" || true)" ;; esac
    [ "$found" = "$(pinned_tests "$cls")" ] || die "$cls has $found tests in source, pinned $(pinned_tests "$cls"): update the pin"
  done
}
ok_line() { if [ "$1" = 1 ]; then echo "OK (1 test)"; else echo "OK ($1 tests)"; fi; }
ONE_PROCESS_TESTS=$(( $(pinned_tests SignInE2ETest) + $(pinned_tests LogoutE2ETest) + $(pinned_tests HomeContentE2ETest) + $(pinned_tests AwardsE2ETest) + $(pinned_tests KudosE2ETest) + $(pinned_tests KudoDetailE2ETest) ))

log() { printf '[e2e %s] %s\n' "$(date -u +%H:%M:%S)" "$*"; }
die() { log "ABORT: $*"; exit 2; }
adbs() { adb -s "$ANDROID_SERIAL" "$@"; }
app_sh() { adbs shell "run-as $APP_ID sh -c '$1'"; }

ACCOUNT="${E2E_GOOGLE_ACCOUNT:-$(sed -n 's/^E2E_GOOGLE_ACCOUNT=//p' "$ANDROID_DIR/local.properties" 2>/dev/null | tr -d '[:space:]')}"
[ -n "$ACCOUNT" ] || die "E2E_GOOGLE_ACCOUNT is not set (environment or android/local.properties)"
mask() { E2E_ACC="$ACCOUNT" perl -pe 's/\Q$ENV{E2E_ACC}\E/<account>/gi'; }
sessions() { docker exec "$DB_CONTAINER" psql -U postgres -tAc "select count(*) from auth.sessions" | tr -d '[:space:]'; }
stored_sessions() { # 0 or 1; "unknown" when the device cannot answer, which never passes for signed out
  local prefs
  prefs="$(app_sh "cat shared_prefs/saa_secure_session.xml 2>/dev/null; echo PREFS-READ" 2>/dev/null)" || true
  case "$prefs" in *PREFS-READ*) printf '%s\n' "$prefs" | grep -c 'name="session"' || true ;; *) echo unknown ;; esac
}
await_device() { for _ in $(seq 1 60); do [ "$(adbs get-state 2>/dev/null)" = device ] && return 0; sleep 1; done; return 1; }

# ---------- preflight: abort before touching anything ----------
verify_pins
[ "$(adbs get-state 2>/dev/null)" = device ] || die "$ANDROID_SERIAL is not an attached device"
# Captured first: `cmd | grep -q` under pipefail can fail on SIGPIPE when grep exits early, aborting a good run.
POWER_STATE="$(adbs shell dumpsys power)"
WINDOW_STATE="$(adbs shell dumpsys window)"
grep -q 'mWakefulness=Awake' <<<"$POWER_STATE" || die "the screen is off: wake and unlock the phone"
grep -q 'isKeyguardShowing=false' <<<"$WINDOW_STATE" || die "the phone is locked: unlock it"
[ "$(adbs shell dumpsys account | grep -c -F "name=$ACCOUNT" || true)" -ge 1 ] \
  || die "the E2E account is not signed in on the device (Settings > Accounts)"
command -v docker >/dev/null || die "docker is not on PATH (start OrbStack)"
[ "$(curl -s -o /dev/null -w '%{http_code}' "$HEALTH_URL")" = 200 ] || die "local Supabase is not healthy (supabase start)"
if adbs shell pm path "$APP_ID" >/dev/null 2>&1; then
  [ "$(stored_sessions)" = 0 ] || die "the app is signed in: log out first (each run starts and ends signed out)"
fi
BASELINE="$(sessions)"
AIRPLANE="$(adbs shell settings get global airplane_mode_on | tr -d '\r')"
STAY_ON="$(adbs shell settings get global stay_on_while_plugged_in | tr -d '\r')"
mkdir -p "$ART"
log "device $ANDROID_SERIAL ready; auth.sessions baseline=$BASELINE; artifacts in ${ART#"$ANDROID_DIR"/}"

LANGUAGE_NORMALISED=0
KUDOS_APPLIED=0
E2E_DAY=""
KUDOS_SQL="$ANDROID_DIR/scripts/e2e/kudos-e2e-fixture.sql"
KUDOS_CLEANUP_SQL="$ANDROID_DIR/scripts/e2e/kudos-e2e-cleanup.sql"
# The Kudos SQL runs in the database container. The account and the ICT day arrive as psql variables, never in the
# file; the output goes through mask, so a database error that names the account prints <account>.
kudos_sql() { # $1 = SQL file; appends to the run's kudos-fixture.txt
  docker exec -i "$DB_CONTAINER" psql -U postgres -q -v ON_ERROR_STOP=1 -v e2e_email="$ACCOUNT" -v e2e_day="$E2E_DAY" \
    <"$1" 2>&1 | mask >>"$ART/kudos-fixture.txt"
}
restore_device() {
  set +e
  if [ "$KUDOS_APPLIED" = 1 ]; then # first, and independent of the device: the database must not keep the fixture
    KUDOS_APPLIED=0
    if kudos_sql "$KUDOS_CLEANUP_SQL"; then log "Kudos fixture undone"
    else log "FAIL: Kudos fixture not undone: run $KUDOS_CLEANUP_SQL by hand (day $E2E_DAY)"; fi
  fi
  if ! await_device; then # e.g. a USB reset: say exactly what is left to put back by hand
    log "DEVICE LOST: restore by hand: airplane_mode_on=$AIRPLANE, adb reverse tcp:54321 tcp:54321, \
stay_on_while_plugged_in=$STAY_ON, app language (files/e2e-language-backup), and log the app out"
    return
  fi
  adbs shell cmd connectivity airplane-mode "$([ "$AIRPLANE" = 1 ] && echo enable || echo disable)" >/dev/null
  adbs reverse tcp:54321 tcp:54321 >/dev/null
  adbs shell settings put global stay_on_while_plugged_in "$STAY_ON"
  if [ "$LANGUAGE_NORMALISED" = 1 ]; then
    adbs shell am force-stop "$APP_ID"
    app_sh "if [ -f files/e2e-language-backup ]; then cp files/e2e-language-backup $DATASTORE; rm files/e2e-language-backup; \
elif [ -f files/e2e-language-none ]; then rm -f $DATASTORE files/e2e-language-none; fi; rm -f no_backup/e2e-saved-app-language"
  fi
  if adbs shell ls "$DEVICE_ARTIFACTS" >/dev/null 2>&1; then
    adbs pull "$DEVICE_ARTIFACTS" "$ART/failures" >/dev/null && adbs shell rm -rf "$DEVICE_ARTIFACTS"
    log "failure screenshots and window dumps: ${ART#"$ANDROID_DIR"/}/failures"
  fi
  log "device restored: airplane_mode_on=$AIRPLANE, reverse tcp:54321, stay_on=$STAY_ON, app language"
}
trap restore_device EXIT

# The Kudos fixture: the E2E account is linked to one seeded sunner and today (ICT) becomes a special day, so the x2
# badge shows. Set before it runs, so a fixture that fails half-way is still undone by restore_device.
E2E_DAY="$(docker exec "$DB_CONTAINER" psql -U postgres -tAc "select (now() at time zone 'Asia/Ho_Chi_Minh')::date" | tr -d '[:space:]')"
[[ "$E2E_DAY" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}$ ]] || die "could not read today's date (ICT) from the database"
KUDOS_APPLIED=1
kudos_sql "$KUDOS_SQL" || die "Kudos fixture failed: see ${ART#"$ANDROID_DIR"/}/kudos-fixture.txt"

if [ "$STAY_ON" = 0 ]; then adbs shell svc power stayon usb; fi # keep the screen on while plugged in
adbs reverse tcp:54321 tcp:54321 >/dev/null

log "installing the debug app and the test APK (install -r keeps the app's data)"
(cd "$ANDROID_DIR" && ./gradlew -q :app:installDebug :app:installDebugAndroidTest) >"$ART/install.txt" 2>&1 \
  || die "install failed: see ${ART#"$ANDROID_DIR"/}/install.txt"

# The app's default language (VN) for the run: J3 must start away from EN and V1 shows Login VN. The language file
# is copied aside inside the app's own data and put back on exit, byte for byte.
adbs shell am force-stop "$APP_ID"
# `&&`: the language file is removed only once its backup exists, so a failed copy never loses it.
app_sh "mkdir -p files; if [ -f $DATASTORE ]; then cp $DATASTORE files/e2e-language-backup; else touch files/e2e-language-none; fi \
&& rm -f $DATASTORE" || die "could not back up the app's language file"
LANGUAGE_NORMALISED=1

# ---------- runs ----------
FAILED=0
STEP_OK=1
instrument() { # $1 = label, $2 = pinned test count, then am instrument filter args. Sets STEP_OK; never stops on a test failure.
  local label="$1" expected="$2" out="$ART/${1//[^A-Za-z0-9_.-]/_}.txt" want
  shift 2
  want="$(ok_line "$expected")"
  # Fed on stdin: adbd logs a shell command line to logcat, and this one carries the account.
  printf "am instrument -w -r %s -e googleAccount '%s' %s\\n" "$*" "$ACCOUNT" "$RUNNER" | adbs shell 2>&1 | mask >"$out" || true
  # am instrument exits 0 even when tests fail: the verdict is in its output. The OK line must carry exactly the pinned count.
  if grep -qE 'FAILURES!!!|INSTRUMENTATION_FAILED|Process crashed' "$out" \
    || [ "$(tr -d '\r' <"$out" | grep -cxF "$want" || true)" -lt 1 ]; then
    STEP_OK=0
    FAILED=1
    log "FAIL $label (expected '$want', got: $(tr -d '\r' <"$out" | grep -E '^OK \(|^FAILURES|INSTRUMENTATION_FAILED' | head -2 | tr '\n' ' '))"
    # The first frames of each failure, account already masked: enough to tell the cause without the device artefacts.
    awk '/^INSTRUMENTATION_STATUS: stack=/{p=1; sub(/^INSTRUMENTATION_STATUS: stack=/, "  "); n=0} /^INSTRUMENTATION_STATUS_CODE/{p=0} p && n++ < 12 {print substr($0, 1, 240)}' "$out" | tr -d '\r' || true
  else
    STEP_OK=1
    log "PASS $label ($want)"
  fi
}

step() { # $1 = journey class, $2 = step method: a cold start of its own
  adbs shell am force-stop "$APP_ID"
  instrument "$1#$2" 1 -e class "$E2E_PKG.$1#$2"
}

journey_j1() {
  step OfflineColdStartJourney step1_signIn_thenTheServerRevokesTheSession
  [ "$STEP_OK" = 1 ] || return 0
  adbs shell cmd connectivity airplane-mode enable
  adbs reverse --remove tcp:54321 # the reverse runs over USB: airplane mode alone still reaches the server
  step OfflineColdStartJourney step2_offlineColdStart_opensHome_andShowsNoDialog
  local offline_ok="$STEP_OK"
  adbs shell cmd connectivity airplane-mode disable
  adbs reverse tcp:54321 tcp:54321 >/dev/null
  [ "$offline_ok" = 1 ] || return 0
  step OfflineColdStartJourney step3_onlineColdStart_showsTheDialog_andOkEndsOnLogin
}

journey_j2() {
  step RevokedSessionJourney step1_revokedInTheBackground_foregroundShowsTheDialogOverProfile
  [ "$STEP_OK" = 1 ] || return 0
  step RevokedSessionJourney step2_afterAKill_theDialogComesBack_andOkEndsOnLogin
}

journey_j3() {
  step LanguageJourney step1_englishPickedOnLogin_thenSignIn_homeIsEnglish
  [ "$STEP_OK" = 1 ] || return 0
  step LanguageJourney step2_coldStart_keepsEnglish_inHomeBothDialogsAndLogin
}

journey_j4() {
  step ColdStartSessionJourney step1_signIn_thenHandOverTheSession
  [ "$STEP_OK" = 1 ] || return 0
  step ColdStartSessionJourney step2_coldStartWithStoredSession_showsHomeData_withNoPopup_andAwardsData
}

case "$ONLY" in
  "")
    adbs shell am force-stop "$APP_ID"
    instrument single-process "$ONE_PROCESS_TESTS" -e annotation "$E2E_PKG.E2E" -e notAnnotation "$E2E_PKG.E2EJourneyStep"
    journey_j1
    journey_j2
    journey_j3
    journey_j4
    ;;
  OfflineColdStartJourney) journey_j1 ;;
  RevokedSessionJourney) journey_j2 ;;
  LanguageJourney) journey_j3 ;;
  ColdStartSessionJourney) journey_j4 ;;
  *#*) step "${ONLY%%#*}" "${ONLY#*#}" ;;
  SignInE2ETest|LogoutE2ETest|HomeContentE2ETest|AwardsE2ETest|KudosE2ETest|KudoDetailE2ETest)
    adbs shell am force-stop "$APP_ID"; instrument "$ONLY" "$(pinned_tests "$ONLY")" -e class "$E2E_PKG.$ONLY" ;;
  *) die "--only $ONLY is not a known E2E class, Class#method or journey" ;;
esac

# ---------- post-conditions ----------
AFTER="$(sessions)"
if [ "$AFTER" != "$BASELINE" ]; then FAILED=1; log "FAIL auth.sessions=$AFTER, baseline=$BASELINE"; fi
if [ "$(stored_sessions)" != 0 ]; then FAILED=1; log "FAIL the app still stores a session"; fi
log "auth.sessions=$AFTER (baseline $BASELINE); app signed out: $([ "$(stored_sessions)" = 0 ] && echo yes || echo NO)"

if [ -z "$ONLY" ]; then # V1: signed-out Login in VN for the visual check (an artifact, not a test)
  V1_OUT="${E2E_V1_OUT:-$ART/e2e-a22-login-vn.png}"
  adbs shell am force-stop "$APP_ID"
  adbs shell am start -W -n "$APP_ID/.MainActivity" >/dev/null
  shown=0
  for _ in $(seq 1 40); do
    adbs shell uiautomator dump /sdcard/saa-e2e-v1.xml >/dev/null 2>&1 || true
    dump="$(adbs exec-out cat /sdcard/saa-e2e-v1.xml 2>/dev/null || true)"
    if grep -q 'Bản quyền thuộc về Sun' <<<"$dump"; then shown=1; break; fi
    sleep 0.5
  done
  adbs shell rm -f /sdcard/saa-e2e-v1.xml
  if [ "$shown" = 1 ]; then adbs exec-out screencap -p >"$V1_OUT"; log "V1 Login VN: $V1_OUT"
  else FAILED=1; log "FAIL V1: Login VN not shown after the run"; fi
fi

if [ "$FAILED" = 0 ]; then log "E2E PASSED"; else log "E2E FAILED"; exit 1; fi
