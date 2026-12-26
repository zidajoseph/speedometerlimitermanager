#!/usr/bin/env bash
# Installe l'app sur l'appareil ou l'émulateur branché et vérifie un trajet simulé.
# Usage : scripts/smoke-test.sh app/build/outputs/apk/debug/app-debug.apk [dossier des captures]
set -euo pipefail

APK=$1
OUT=${2:-build/smoke-test}
PKG=xyz.zidajoseph.speedometerlimitermanager.debug
CODE=xyz.zidajoseph.speedometerlimitermanager
mkdir -p "$OUT"

sh_() { adb shell "$@" | tr -d '\r'; }
step() { echo "--- $*"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }

fail() {
  echo "ÉCHEC : $*" >&2
  shot echec || true
  adb logcat -d > "$OUT/logcat.txt" || true
  exit 1
}

# Réessaie une vérification pendant 60 s : un émulateur de CI est lent.
expect() {
  local what=$1; shift
  for _ in $(seq 30); do
    if "$@"; then echo "OK : $what"; return; fi
    sleep 2
  done
  fail "$what"
}

# La vitesse de la commande « geo fix » est en nœuds. Les mesures se répètent, comme avec un vrai GPS.
FEEDER=
stop_drive() { if [ -n "$FEEDER" ]; then kill "$FEEDER" 2>/dev/null || true; wait "$FEEDER" 2>/dev/null || true; FEEDER=; fi; }
drive() {
  stop_drive
  local knots; knots=$(awk "BEGIN { print $1 / 1.852 }")
  ( i=0; while true; do i=$((i + 1)); adb emu geo fix "2.35$((1000 + i))" 48.85 35 8 "$knots" > /dev/null 2>&1 || true; sleep 1; done ) &
  FEEDER=$!
}
trap stop_drive EXIT

service_foreground() { sh_ dumpsys activity services "$PKG" | grep -q "isForeground=true"; }
alerting() { sh_ dumpsys audio | sed -n '/Audio Focus stack/,/^$/p' | grep -q "$PKG"; }
silent() { ! alerting; }
bubble_shown() { sh_ dumpsys window windows | grep -A25 "$PKG" | grep -Eq "ty=(APPLICATION_OVERLAY|2038)"; }
bubble_hidden() { ! bubble_shown; }
screen_has() { sh_ uiautomator dump /sdcard/ui.xml > /dev/null 2>&1; sh_ cat /sdcard/ui.xml | grep -q "text=\"$1\""; }
alive() { [ -n "$(sh_ pidof $PKG)" ]; }

step "Installation"
SDK=$(sh_ getprop ro.build.version.sdk)
adb install -r "$APK"
for p in ACCESS_FINE_LOCATION ACCESS_COARSE_LOCATION; do sh_ pm grant $PKG android.permission.$p; done
[ "$SDK" -ge 29 ] && sh_ pm grant $PKG android.permission.ACCESS_BACKGROUND_LOCATION
[ "$SDK" -ge 33 ] && sh_ pm grant $PKG android.permission.POST_NOTIFICATIONS
sh_ appops set $PKG SYSTEM_ALERT_WINDOW allow
sh_ dumpsys deviceidle whitelist +$PKG > /dev/null
sh_ settings put secure location_mode 3 || true

step "Premier lancement"
sh_ am start -W -n "$PKG/$CODE.MainActivity" > /dev/null
expect "l'écran des autorisations s'affiche" screen_has "Commencer à rouler"
shot 1-premier-lancement
BOUNDS=$(sh_ cat /sdcard/ui.xml | grep -o 'text="Commencer à rouler"[^>]*bounds="[^"]*"' | grep -o '\[.*\]' | tr '[],' '   ')
read -r x1 y1 x2 y2 <<< "$BOUNDS"
sh_ input tap $(((x1 + x2) / 2)) $(((y1 + y2) / 2))
expect "le service tourne au premier plan" service_foreground

step "Conduite à 45 puis 60 km/h"
drive 45
expect "la vitesse 45 s'affiche" screen_has 45
silent || fail "aucune alerte ne doit sonner à 45 km/h"
shot 2-conduite
drive 60
expect "la vitesse 60 s'affiche" screen_has 60
expect "l'alerte sonne" alerting
shot 3-alerte

step "App en arrière-plan"
bubble_hidden || fail "la bulle doit être cachée quand l'app est à l'écran"
sh_ input keyevent KEYCODE_HOME
expect "la bulle s'affiche" bubble_shown
expect "l'alerte sonne toujours" alerting
sleep 2
shot 4-bulle

step "Perte du signal"
stop_drive
expect "l'alerte s'arrête" silent

step "Consommation avec la bulle, à 45 km/h"
drive 45
sleep 5
PID=$(sh_ pidof $PKG)
ticks() { sh_ cat "/proc/$PID/stat" | awk '{ print $14 + $15 }'; }
T0=$(ticks); sleep 30; T1=$(ticks)
{
  echo "Android API $SDK, émulateur"
  echo "Processeur : $(awk "BEGIN { printf \"%.1f\", ($T1 - $T0) / 30 }") % d'un cœur"
  sh_ dumpsys meminfo $PKG | grep -E "TOTAL( PSS:)? +[0-9]+" | head -1
} | tee "$OUT/consommation.txt"

step "Redémarrage de l'appareil"
stop_drive
adb reboot
sleep 5
adb wait-for-device
expect "l'appareil a redémarré" test "$(adb wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 1; done; echo ok' | tr -d '\r')" = ok
expect "la surveillance reprend seule" service_foreground
alive || fail "l'app doit tourner"

step "Plantages"
CRASHES=$(adb logcat -d -b crash | grep -c "$PKG" || true)
[ "$CRASHES" = 0 ] || fail "l'app a planté"
adb logcat -d > "$OUT/logcat.txt"
echo "Tout est bon."
