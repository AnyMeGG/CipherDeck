#!/system/bin/sh
# Called by the app through su. ROOTFS is a fixed app-private path supplied by the app.
set -eu
ROOTFS="$1"
[ -x "$ROOTFS/bin/bash" ] || [ -x "$ROOTFS/usr/bin/bash" ] || { echo 'Debian rootfs is missing bash'; exit 2; }
mkdir -p "$ROOTFS/proc" "$ROOTFS/sys" "$ROOTFS/dev" "$ROOTFS/dev/pts" "$ROOTFS/tmp" "$ROOTFS/run"
grep -F " $ROOTFS/proc " /proc/mounts >/dev/null || mount -t proc proc "$ROOTFS/proc"
grep -F " $ROOTFS/sys " /proc/mounts >/dev/null || mount --rbind /sys "$ROOTFS/sys"
mount --make-rslave "$ROOTFS/sys" 2>/dev/null || true
grep -F " $ROOTFS/dev " /proc/mounts >/dev/null || mount --rbind /dev "$ROOTFS/dev"
mount --make-rslave "$ROOTFS/dev" 2>/dev/null || true
grep -F " $ROOTFS/dev/pts " /proc/mounts >/dev/null || mount --bind /dev/pts "$ROOTFS/dev/pts"
echo 'Debian chroot mount points are ready.'
