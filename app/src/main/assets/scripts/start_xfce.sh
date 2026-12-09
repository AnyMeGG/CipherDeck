#!/usr/bin/env bash
# PentestDroid - start XFCE desktop inside the Debian core (display :1)
mkdir -p /root/.vnc /tmp/.X11-unix
cat > /root/.vnc/xstartup <<'EOF'
#!/bin/sh
unset SESSION_MANAGER
unset DBUS_SESSION_BUS_ADDRESS
exec startxfce4
EOF
chmod +x /root/.vnc/xstartup

# stop any previous session on :1
vncserver -kill :1 >/dev/null 2>&1 || true
sleep 1

# listen only on localhost; the Android app shares the kernel network
vncserver :1 -localhost yes -geometry 1280x720 -depth 16 -rfbport 5901 2>&1 | tail -n4
sleep 2
pgrep -a Xvnc || { echo "[!] Xvnc did not start - install tigervnc + xfce4 (Core Manager)"; exit 1; }
echo "XFCE_START_OK (connect to 127.0.0.1:5901)"
