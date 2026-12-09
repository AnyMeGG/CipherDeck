#!/system/bin/sh
set -eu
ROOTFS="$1"
for p in dev/pts dev sys proc; do
  grep -F " $ROOTFS/$p " /proc/mounts >/dev/null && umount -R "$ROOTFS/$p" 2>/dev/null || true
done
echo 'Debian chroot mount points released.'
