#!/system/bin/sh
set -eu
ROOTFS="$1"
[ -d "$ROOTFS/etc" ] || { echo 'No Debian rootfs found.'; exit 2; }
mkdir -p "$ROOTFS/tmp" "$ROOTFS/var/tmp" "$ROOTFS/run" "$ROOTFS/proc" "$ROOTFS/sys" "$ROOTFS/dev/pts"
chmod 1777 "$ROOTFS/tmp" "$ROOTFS/var/tmp"
[ -f "$ROOTFS/etc/resolv.conf" ] || printf 'nameserver 1.1.1.1\nnameserver 9.9.9.9\n' > "$ROOTFS/etc/resolv.conf"
echo 'Basic rootfs layout repair completed.'
