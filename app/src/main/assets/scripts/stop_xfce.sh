#!/usr/bin/env bash
# PentestDroid - stop the XFCE desktop inside the Debian core
vncserver -kill :1 2>&1 || killall Xvnc 2>/dev/null || true
pkill -f xfce4-session 2>/dev/null || true
sleep 1
pgrep -x Xvnc >/dev/null && echo "[!] Xvnc still running" || echo "XFCE_STOP_OK"
