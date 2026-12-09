#!/usr/bin/env bash
# PentestDroid - nuclei installer (Debian core, ARM64)
set -e
ARCH="$(uname -m)"
if [ "$ARCH" != "aarch64" ] && [ "$ARCH" != "arm64" ]; then
  echo "[!] nuclei upstream ships linux_arm64 builds; this core is $ARCH"
  exit 1
fi
URL="$(curl -s https://api.github.com/repos/projectdiscovery/nuclei/releases/latest \
  | grep -o 'https://[^"]*nuclei_[^"]*linux_arm64\.zip' | head -n1)"
if [ -z "$URL" ]; then
  echo "[!] could not resolve the latest nuclei release"
  exit 1
fi
echo "[+] downloading $URL"
curl -fL "$URL" -o /tmp/nuclei.zip
rm -rf /tmp/nuclei && mkdir -p /tmp/nuclei
unzip -o /tmp/nuclei.zip -d /tmp/nuclei >/dev/null
install -m 755 /tmp/nuclei/nuclei /usr/local/bin/nuclei
nuclei -version
echo "[+] nuclei installed; run 'nuclei -update-templates' once"
