#!/usr/bin/env bash
# Temporary: see .github/workflows/tmp-shots.yml.
set -x
s=emulator-5554; pkg=com.bradflaugher.blauncher.debug
a() { adb -s $s "$@"; }
snap() { sleep "${2:-2}"; a exec-out screencap -p > "out/$1.png"; }
ui() { a shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; a shell cat /sdcard/u.xml; }
# Centre of the first node matching a pattern, tapped.
tap() {
  local b; b=$(ui | sed "s|>|>\n|g" | grep -E "$1" | head -1 | grep -oE 'bounds="[^"]*"' | grep -oE '[0-9]+' | tr '\n' ' ')
  [ -n "$b" ] || { echo "no node: $1"; return 1; }
  set -- $b; a shell input tap $((($1+$3)/2)) $((($2+$4)/2))
}
link() { printf '{"id":"%s","kind":"WEB_LINK","label":"%s","glyph":"%s","iconSource":"GLYPH","url":"https://example.com/%s"}' "$1" "$2" "$3" "$1"; }
prefs() { # wallpaper size lock
  local dock="[$(link chat Messages CHAT),$(link print '3D printer' PRINTER_3D),{\"id\":\"builtin_app_drawer\",\"kind\":\"APP_DRAWER\",\"label\":\"Apps\",\"glyph\":\"SEARCH\",\"iconSource\":\"GLYPH\"},$(link cam Camera CAMERA),$(link game Games GAMEPAD)]"
  dock=${dock//\"/&quot;}
  cat > /tmp/p.xml <<X
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
<boolean name="FIRST_OPEN" value="false" />
<int name="TIPS_REVISION" value="3" />
<long name="LAUNCHER_RECREATE_TIMESTAMP" value="$(($(date +%s)+36000))000" />
<boolean name="SHOW_WALLPAPER" value="$1" />
<string name="DOCK_ICON_SIZE">$2</string>
<string name="PARENT_LOCK">$3</string>
<string name="HOME_SHORTCUTS">$dock</string>
</map>
X
  a shell am force-stop $pkg
  local d=/data/data/$pkg own; own=$(a shell stat -c %U $d | tr -d '\r')
  a shell mkdir -p $d/shared_prefs
  a push /tmp/p.xml $d/shared_prefs/app.olauncher.xml
  a shell chown -R $own:$own $d/shared_prefs; a shell chmod 771 $d/shared_prefs; a shell chmod 660 $d/shared_prefs/app.olauncher.xml; a shell restorecon -R $d/shared_prefs
  a shell am start -n $pkg/app.olauncher.MainActivity --ez skip_tips true; sleep 4
}
root=$(pwd); mkdir -p app/build/outputs/apk/debug; cp apks/new.apk app/build/outputs/apk/debug/app-debug.apk
a root; a wait-for-device
for dev in phone seven ten; do
  bash tools/screenshots/prepare-device.sh $s $dev; sleep 3
  prefs false STANDARD OFF; snap ${dev}_dock_standard
  prefs false LARGE SETTINGS_AND_APPS; snap ${dev}_dock_large
  tap 'content-desc="Apps"'; sleep 2; a shell input text 1; snap ${dev}_gate
  a shell input keyevent BACK; a shell input keyevent BACK; sleep 1
  prefs false LARGE SETTINGS; w=$(a shell wm size | tail -1 | grep -oE '[0-9]+x[0-9]+'); x=$((${w%x*}/2)); y=$((${w#*x}*45/100))
  a shell input swipe $x $y $x $y 900; snap ${dev}_gate_settings
  prefs false LARGE OFF; a shell input swipe $x $y $x $y 900; sleep 2; snap ${dev}_settings
  tap 'text="Search settings' ; a shell input text parent; sleep 1; a shell input keyevent BACK; snap ${dev}_settings_lock
done
# The ghosting: wallpaper on, animations on, drawer opened from the dock.
bash tools/screenshots/prepare-device.sh $s ten
for k in window_animation_scale transition_animation_scale animator_duration_scale; do a shell settings put global $k 1; done
a shell cmd wallpaper set-dim-amount 0
for v in new opaque_old opaque_new; do
  a install -r apks/$v.apk; prefs true LARGE OFF; snap ghost_${v}_home
  tap 'content-desc="Apps"'; sleep 1; a shell input keyevent BACK; snap ghost_${v}_drawer 3
  a shell input keyevent HOME; sleep 1; a shell input tap 1 1
done
a logcat -d | grep -E "AndroidRuntime|FATAL" > out/crash.txt
a shell dumpsys SurfaceFlinger | grep -iA3 "blauncher" | head -40 > out/sf.txt
exit 0
