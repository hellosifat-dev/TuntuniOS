#!/bin/bash
# Puts CogNova into a system image, so that it is written to a device in one go. For Linux (or WSL); needs e2fsprogs.
#   scripts/build_image.sh BASE.raw.img THEME_FOLDER BOOTANIMATION.zip OUT.raw.img [SIZE_IN_MIB]
# THEME_FOLDER comes from scripts/build_theme.py; home/build/cognova-home.apk from scripts/build_apk.ps1.
# Newer base images share blocks between files and cannot be written to, so the copy is made larger and undone first.
# Nothing is mounted and no root is needed. The base image itself is not changed.
set -euo pipefail
root=$(cd "$(dirname "$0")/.." && pwd)
base=$1 theme=$2 animation=$3 out=$4 size=${5:-1700}
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
fail() { echo "stopped: $1" >&2; exit 1; }
for file in "$base" "$animation" "$root/home/build/cognova-home.apk"; do [ -s "$file" ] || fail "$file is missing"; done
ls "$theme"/theme-*.apk >/dev/null || fail "no look in $theme"
[ ! -e "$out" ] || fail "$out is there already"

check() { local code=0; e2fsck "$@" >"$work/fsck.log" 2>&1 || code=$?; [ $code -le 1 ] || { tail -20 "$work/fsck.log" >&2; fail "file system check, code $code"; }; }
# cp stops with an input/output error on a Windows drive under WSL; a plain copy does not
dd if="$base" of="$out" bs=4M status=none
[ "$(sha256sum <"$base")" = "$(sha256sum <"$out")" ] || fail "the copy is not the same as the base"
check -fy "$out"
resize2fs "$out" "${size}M" >"$work/resize.log" 2>&1 || { cat "$work/resize.log" >&2; fail "making it larger"; }
check -fy -E unshare_blocks "$out"

steps=$work/steps; : >"$steps"
label() {   # path, label: the kernel wants the zero at its end
    local file=$work/label-$2; printf 'u:object_r:%s:s0\0' "$2" >"$file"
    echo "ea_set -f $file $1 security.selinux" >>"$steps"
}
folder() { debugfs -R "stat $1" "$out" 2>/dev/null | grep -q "Type: directory" || { echo "mkdir $1" >>"$steps"; owner "$1" 040755; label "$1" "$2"; }; }
owner() { printf 'sif %s mode %s\nsif %s uid 0\nsif %s gid 0\n' "$1" "$2" "$1" "$1" >>"$steps"; }
put() {     # file, place, mode, label
    local copy; copy=$work/$(echo "$2" | tr / _); cp "$1" "$copy"
    debugfs -R "stat $2" "$out" 2>/dev/null | grep -q "Type: regular" && echo "rm $2" >>"$steps"
    echo "write $copy $2" >>"$steps"; owner "$2" "0100$3"; label "$2" "$4"
    echo "$copy $2" >>"$work/placed"
}

folder /system/priv-app/CogNovaHome system_file
put "$root/home/build/cognova-home.apk" /system/priv-app/CogNovaHome/CogNovaHome.apk 644 system_file
put "$root/system/privapp-permissions-cognova.xml" /system/etc/permissions/privapp-permissions-cognova.xml 644 system_file
put "$root/system/cognova-facts" /system/bin/cognova-facts 755 phhsu_exec
put "$root/system/cognova.rc" /system/etc/init/cognova.rc 644 system_file
put "$animation" /system/media/bootanimation.zip 644 system_file
for file in "$theme"/theme-*.apk; do put "$file" "/system/product/overlay/${file##*/}" 644 vendor_overlay_file; done

# Name, brand and version. From Android 10 on each part of the system has its own copy, and the product's counts first.
for place in /system/build.prop /system/product/build.prop /system/system_ext/build.prop; do
    debugfs -R "cat $place" "$out" 2>/dev/null >"$work/prop"
    [ -s "$work/prop" ] || continue
    release=$(grep -m1 '^ro.build.version.release=' "$work/prop" | cut -d= -f2) || true
    id=$(grep -m1 '^ro.build.id=' "$work/prop" | cut -d= -f2) || true
    sed -i -E -e 's/^(ro\.product\.([a-z_]+\.)?model)=.*/\1=CogNova Tablet/' \
        -e 's/^(ro\.product\.([a-z_]+\.)?(brand|manufacturer))=.*/\1=CogNova/' \
        -e 's/^(ro\.product\.([a-z_]+\.)?name)=.*/\1=cognova/' \
        -e 's/^(ro\.product\.([a-z_]+\.)?device|ro\.build\.product)=.*/\1=cognova_tablet/' \
        -e "s/^ro\.build\.display\.id=.*/ro.build.display.id=CogNova OS 1.0 (Android $release, $id)/" "$work/prop"
    put "$work/prop" "$place" 600 system_file
done

debugfs -w -f "$steps" "$out" >"$work/debugfs.log" 2>&1
grep -vE '^debugfs|^Allocated inode|^$' "$work/debugfs.log" >&2 && fail "putting the files in"
check -fy "$out"
check -fn "$out"
while read -r copy place; do
    debugfs -R "cat $place" "$out" 2>/dev/null | cmp -s - "$copy" || fail "$place is not the same after writing"
    debugfs -R "ea_get $place security.selinux" "$out" 2>/dev/null | grep -q u:object_r || fail "$place has no label"
done <"$work/placed"
echo "$(wc -l <"$work/placed") files in $out"
dumpe2fs -h "$out" 2>/dev/null | grep -E '^(Filesystem features|Block count|Free blocks)'
