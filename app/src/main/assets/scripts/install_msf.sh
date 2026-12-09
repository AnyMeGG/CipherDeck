#!/usr/bin/env bash
# PentestDroid - Metasploit Framework installer (official omnibus wrapper)
set -e
curl -fsSL \
  https://raw.githubusercontent.com/rapid7/metasploit-omnibus/master/config/templates/metasploit-framework-wrappers/msfupdate.erb \
  -o /tmp/msfinstall
chmod 755 /tmp/msfinstall
/tmp/msfinstall
msfconsole -v || true
echo "[+] metasploit installed at /opt/metasploit-framework"
echo "[i] first msfconsole start can take several minutes"
