# On the device, as root: waits until the cable is out, then encrypts /data in place (Android 11, full-disk encryption).
#   adb push scripts/encrypt_data.sh /data/local/tmp/ ; adb shell sh /data/local/tmp/encrypt_data.sh rehearse | go
# Rehearse first: it changes nothing and writes to /dev/cognova/log. After "go" the log is /cache/cognova-encrypt.log.
# Used once, on the XPad Air 6, where it kept everything. COPY WHAT YOU NEED FIRST: a failure half-way costs all of /data.
# The device restarts by itself, so leave it off the cable until its home screen is back.
# To call it off while it waits: touch /dev/cognova/off
# Everything up to "vdc" can be undone by a restart. After it, /data depends on the encryption being finished.
[ "$1" = go ] || [ "$1" = rehearse ] || [ "$1" = try ] || { echo "say rehearse or go"; exit 2; }
meta=/dev/block/by-name/metadata; [ -e $meta ] || meta=/dev/block/platform/mtk-msdc.0/11230000.msdc0/by-name/metadata
if [ "$0" != /dev/cognova/run.sh ]; then       # /data is unmounted later, so nothing may be open there
    mkdir -p /dev/cognova; rm -f /dev/cognova/off; cp "$0" /dev/cognova/run.sh; cd /; exec sh /dev/cognova/run.sh "$1"
fi
[ "$1" = try ] || exec >/dev/cognova/log 2>&1 </dev/null
stopped() { echo "STOPPED: $1"; echo cognova_encrypt >/sys/power/wake_unlock; exit 1; }
echo $$ >/acct/cgroup.procs; echo cognova_encrypt >/sys/power/wake_lock
level() { cat /sys/class/power_supply/battery/capacity; }
[ "$(getprop ro.crypto.state)" = unencrypted ] || stopped "already encrypted"
grep -q "^on defaultcrypto" /system/etc/init/vdc.rc || stopped "this system could not open the data at start"
[ "$(dd if=$meta bs=4096 2>/dev/null | tr -d '\0' | wc -c)" = 0 ] || stopped "the place for the key is not empty"
[ "$(level)" -ge 50 ] || stopped "battery under 50%"

# The shared storage (sdcardfs, on /data/media) keeps /data busy as well, and on Android 11 most of it lies under a fuse mount.
places() { cut -d' ' -f1-3 /proc/mounts | grep -E "/by-name/userdata |^/dev/block/dm-|^/data/media " | cut -d' ' -f2 | sort -r; }
# Who has a file, a working folder or a mapped file in there. "find -lname" finds nothing in /proc on this tablet: use ls.
holders() {
    in='-> \/(data|storage|mnt\/(user|runtime|pass_through|installer|androidwritable))(\/|$)'
    { ls -l /proc/[0-9]*/fd | sed -nE "/^\/proc\//{s/[^0-9]//g;h;};/$in/{g;p;}"
      ls -ld /proc/[0-9]*/cwd /proc/[0-9]*/root | sed -nE "/$in/s/.* \/proc\/([0-9]+)\/.*/\1/p"
      grep -l " /data/" /proc/[0-9]*/maps | cut -d/ -f3; } 2>/dev/null | sort -un |
    while read p; do case "$p" in 1|$$|$(pidof vold)) ;; *) [ -d /proc/$p ] && echo "$p $(service $p) $(tr '\0' ' ' </proc/$p/cmdline | cut -c1-50)";; esac; done
}
service() { n=$(getprop | grep "init.svc_debug_pid" | grep "\[$1\]$" | sed "s/.*debug_pid\.//; s/\].*//"); echo "${n:--}"; }
# init starts a killed service again at once, so services are stopped by name and only the rest is killed
send_away() { holders | while read p name what; do echo "sending away $p $name $what"; if [ $name = - ]; then kill -9 $p; else setprop ctl.stop $name; fi; done; }
let_go() {
    for place in $(cut -d' ' -f2,3 /proc/mounts | grep " fuse$" | cut -d' ' -f1 | sort -r); do umount -l $place; done
    for place in $(places); do umount $place; done
}
keep() { cp /dev/cognova/log /cache/cognova-encrypt.log; sync; }     # /dev is empty after a restart
if [ "$1" = try ]; then                        # in a mount namespace of its own: nobody else sees it
    for m in $(cut -d" " -f5 /proc/self/mountinfo); do mount -o private none $m; done 2>/dev/null
    grep -v "/libminijail.so " /proc/self/mountinfo | grep -qE " (shared|master):" && stopped "not alone here, nothing touched"
    let_go; echo "left after letting go: $(places | wc -l)"; places; exit 0
fi
echo "mounted from the data partition:"; places
places | grep -qx /data || stopped "cannot see where /data is mounted"
if [ "$1" = rehearse ]; then
    echo "have files open in /data now:"; holders | wc -l; echo "of them, not apps:"; holders | grep -v "^[0-9]* - "; unshare -m sh $0 try; echo "REHEARSAL: nothing changed"
    echo cognova_encrypt >/sys/power/wake_unlock; exit 0
fi
echo "READY, waiting for the cable to be pulled"; n=0; quiet=0
while [ $quiet -lt 20 ]; do          # a cable that only moved must not begin it
    if cat /sys/class/power_supply/usb/online /sys/class/power_supply/ac/online | grep -q 1; then quiet=0; else quiet=$((quiet + 1)); fi
    [ -e /dev/cognova/off ] && stopped "called off"
    n=$((n + 1)); [ $n -gt 86400 ] && stopped "nobody pulled the cable"
    sleep 1
done
keep; sync; stop; sleep 4; echo "stopped the apps"; keep
n=0
while [ -n "$(places)" ]; do
    let_go
    [ -z "$(places)" ] && break
    send_away
    n=$((n + 1)); [ $n -gt 15 ] && { echo "could not let go of /data; starting again unchanged"; places; holders; ps -A -o PID,PPID,NAME; keep; reboot; exit 1; }
    sleep 1
done
grep -q " /data " /proc/mounts && { echo "/data is still there; starting again unchanged"; keep; reboot; exit 1; }
echo "data is free, encrypting"
keep; vdc --wait cryptfs enablecrypto; echo "vdc said $?"; n=0
while sleep 5; do
    now=$(getprop vold.encrypt_progress); echo "progress $now"; keep; n=$((n + 1))
    case "$now" in
    error_not_encrypted)                       # nothing written to /data: take back the half-made key, which was all zeros before
        echo "not encrypted, data untouched; starting again as before"; logcat -d -t 200
        dd if=/dev/zero of=$meta bs=4096 2>/dev/null; keep; reboot; exit 1;;
    "") [ $n -gt 60 ] && { echo "it never began; starting again, key place left as it is"; keep; reboot; exit 1; };;
    esac
done
