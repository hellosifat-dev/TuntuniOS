#!/system/bin/sh
# Runs on the device as root, started by scripts/apply_system.ps1. $1 holds the files. Safe to run again.
from=$1
fail() { echo "stopped: $1"; exit 1; }
[ "$(id -u)" = 0 ] || fail "not root"
mount -o rw,remount / || fail "the system partition cannot be written"

put() {   # file, place, mode, label
    mkdir -p "$(dirname "$2")" && cp "$from/$1" "$2" && chown root:root "$2" && chmod "$3" "$2" && chcon "u:object_r:$4:s0" "$2" || fail "$2"
    [ "$(md5sum < "$from/$1")" = "$(md5sum < "$2")" ] || fail "$2 is not the same after copying"
}
# only our own: from Android 10 on the system keeps its own packages in the same folder
rm -f /system/product/overlay/theme-*.apk
put cognova-home.apk /system/priv-app/CogNovaHome/CogNovaHome.apk 644 system_file
for file in "$from"/theme-*.apk; do name=${file##*/}; put "$name" "/system/product/overlay/$name" 644 vendor_overlay_file; done
chmod 755 /system/priv-app/CogNovaHome /system/product/overlay
chcon u:object_r:vendor_overlay_file:s0 /system/product/overlay
put cognova-facts /system/bin/cognova-facts 755 phhsu_exec
put cognova.rc /system/etc/init/cognova.rc 644 system_file
[ -f "$from/bootanimation.zip" ] && put bootanimation.zip /system/media/bootanimation.zip 644 system_file

[ -f /system/build.prop.before-cognova ] || cp -p /system/build.prop /system/build.prop.before-cognova
sed -i -e 's/^ro.product.model=.*/ro.product.model=CogNova Tablet/' \
    -e 's/^ro.product.brand=.*/ro.product.brand=CogNova/' \
    -e 's/^ro.product.manufacturer=.*/ro.product.manufacturer=CogNova/' \
    -e 's/^ro.product.name=.*/ro.product.name=cognova/' \
    -e 's/^ro.product.device=.*/ro.product.device=cognova_tablet/' \
    -e 's/^ro.build.product=.*/ro.build.product=cognova_tablet/' \
    -e "s/^ro.build.display.id=.*/ro.build.display.id=CogNova OS 1.0 (Android $(getprop ro.build.version.release), $(getprop ro.build.id))/" /system/build.prop
# the name other devices see; only the image's own name is replaced, not one the owner gave
case "$(settings get global device_name)" in *[Tt]reble*|null) settings put global device_name "CogNova Tablet";; esac
# Android keeps what it read from an older copy of these apps; only that copy goes
rm -rf /data/system/package_cache/*/CogNovaHome* /data/system/package_cache/*/cognova-*.apk* /data/system/package_cache/*/theme-*.apk*
# the "recent apps" screen keeps pictures of the old icons; it draws them again when this cache is gone
am force-stop com.android.launcher3
rm -f /data/data/com.android.launcher3/databases/app_icons.db /data/data/com.android.launcher3/databases/app_icons.db-shm /data/data/com.android.launcher3/databases/app_icons.db-wal
sync
echo "applied; restart the device"
