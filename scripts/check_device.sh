# On the device, as root: is the whole CogNova layer there and working? It only looks, and changes nothing.
#   adb push scripts/check_device.sh /data/local/tmp/ ; adb shell sh /data/local/tmp/check_device.sh
app=codes.sifat.cognova; bad=0
is() { if [ "$2" = yes ]; then echo "ok    $1"; else echo "FAIL  $1 ${3:+($3)}"; bad=$((bad + 1)); fi; }
has() { case "$1" in *"$2"*) echo yes;; *) echo no;; esac; }
same() { [ "$1" = "$2" ] && echo yes || echo no; }

is "started" "$(same "$(getprop sys.boot_completed)" 1)"
name=$(getprop ro.build.display.id); is "name of the system" "$(has "$name" "CogNova OS")" "$name"
is "name of the device" "$(has "$(getprop ro.product.model)" CogNova)" "$(getprop ro.product.model)"
home=$(cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN | tail -1)
is "home screen" "$(has "$home" "$app/")" "$home"
is "home came with the system" "$([ -s /system/priv-app/CogNovaHome/CogNovaHome.apk ] && echo yes)"
info=$(dumpsys package $app)
is "home may change light and dark" "$(has "$info" "MODIFY_DAY_NIGHT_MODE: granted=true")"
looks=$(ls /system/product/overlay/theme-*.apk 2>/dev/null | wc -l)
on=$(cmd overlay list | grep -c "^\[x\] $app.theme")
is "looks switched on: $on of $looks" "$([ "$looks" -gt 0 ] && [ "$on" = "$looks" ] && echo yes)" "$(cmd overlay list | grep "$app.theme" | grep -v '^\[x\]' | tr '\n' ' ')"
other=$(cmd overlay list | grep '^\[x\]' | grep -v "$app" | grep accent)
is "no other accent colour" "$(same "$other" "")" "$other"
is "size of the storage chip" "$([ "$(getprop ro.cognova.flash_mib)" -gt 0 ] 2>/dev/null && echo yes)" "$(getprop ro.cognova.flash_mib)"
is "size of the memory chip" "$([ "$(getprop ro.cognova.ram_mib)" -gt 0 ] 2>/dev/null && echo yes)" "$(getprop ro.cognova.ram_mib)"
cameras=$(dumpsys media.camera 2>/dev/null | sed -n 's/^Number of camera devices: //p')
is "cameras found: $cameras" "$([ "$cameras" -gt 0 ] 2>/dev/null && echo yes)"
is "sound output" "$(has "$(dumpsys media.audio_flinger)" "Output thread")"
is "Wi-Fi with internet" "$(dumpsys connectivity | grep NetworkAgentInfo | grep WIFI | grep -q VALIDATED && echo yes)"
crashed=$(logcat -d -b crash | grep -cE 'FATAL EXCEPTION|Fatal signal'); is "no crashes since the start" "$(same "$crashed" 0)" "$crashed"
echo "      storage encryption: $(getprop ro.crypto.state)"
echo "      SELinux: $(getenforce)"
[ $bad = 0 ] && echo "ALL OK" || { echo "$bad to look at"; exit 1; }
