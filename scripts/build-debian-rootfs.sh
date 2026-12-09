#!/usr/bin/env bash
set -euo pipefail

# Build on a native ARM64 Linux host. No QEMU or emulation is used.
if [[ "$(uname -m)" != "aarch64" && "$(uname -m)" != "arm64" ]]; then
  echo "This script requires a native ARM64 Linux host (found: $(uname -m))." >&2
  exit 2
fi
command -v debootstrap >/dev/null || { echo "Install debootstrap first." >&2; exit 2; }
ROOTFS="${1:-$PWD/debian-trixie-arm64}"
OUTPUT="${2:-$PWD/debian-trixie-arm64.tar.gz}"
if [[ -e "$ROOTFS" ]]; then echo "Refusing to reuse existing path: $ROOTFS" >&2; exit 2; fi
sudo debootstrap --arch=arm64 --variant=minbase trixie "$ROOTFS" https://deb.debian.org/debian
sudo chroot "$ROOTFS" /bin/bash -lc 'apt-get update && apt-get clean && rm -rf /var/lib/apt/lists/*'
sudo tar --numeric-owner -czf "$OUTPUT" -C "$ROOTFS" .
echo "Created: $OUTPUT"
echo "Import this archive in CipherDeck > Core Manager."
