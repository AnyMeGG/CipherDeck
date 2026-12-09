# Module implementation matrix

| # | Module | Current behavior | Deliberately omitted |
|---:|---|---|---|
| 1 | Dashboard | OS/ABI/storage, Wi-Fi and Bluetooth status, root check, app settings shortcuts | Hardware capability guarantees that depend on the vendor kernel |
| 2 | WiFi Networks | Passive scan cache and current-link information | Deauth, handshake capture, client enumeration, WPS attacks |
| 3 | Handshakes | Local capture-file library, manual BSSID/ESSID labels, timestamps, rename, SAF export | Hash cracking, online upload, credential recovery |
| 4 | WhisperPair | BLE advertisement scan | Fast Pair account-key handling, CVE exploitation, HFP audio injection |
| 5 | Local Network | Private Wi-Fi `/24` discovery, reachability and selected TCP port checks | Arbitrary CIDR ranges, internet-wide scanning, aggressive OS fingerprinting |
| 6 | Nmap | Fixed TCP-connect/service-version scan of one RFC1918 IPv4 address | Custom arguments and NSE script execution |
| 7 | Web Scanner | One-request HTTPS response-header review | Nuclei template execution, fuzzing, injection and exploit checks |
| 8 | Metasploit | Read-only package inventory and defensive workflow guidance | Exploit console, sessions, msfvenom and payload generation |
| 9 | HID Attacks | Static DuckyScript-like syntax lint | USB keyboard injection and live DuckyScript execution |
| 10 | USB Arsenal | USB host device/interface inventory | USB gadget ConfigFS, HID, RNDIS/ECM/ACM and mass-storage impersonation |
| 11 | Arsenal | Fixed defensive recipe buttons and read-only inventories | Exploit database and arbitrary command dispatch |
| 12 | GeoMac | Wi-Fi observation CSV, manual-coordinate KML, OpenStreetMap link | Third-party BSSID geolocation or automatic person/location inference |
| 13 | MAC Changer | Read-only interface/MAC inventory and Android Wi-Fi settings | Forced interface MAC spoofing or persistence |
| 14 | VNC Desktop | Allowlisted XFCE/TigerVNC install, localhost-only VNC server start/stop | Embedded VNC viewer; an external trusted viewer is needed |
| 15 | Terminal | Fixed read-only Debian diagnostic commands | Free-form Bash or arbitrary privileged command execution |
| 16 | Core Manager | Rootfs import validation, native chroot mount/unmount/repair, defensive APT allowlist | Root installation, bootloader changes, kernel patching or unsupported-device workarounds |

This matrix is the source of truth for what the current code actually does. The project is a defensive foundation and not a drop-in replacement for a full offensive distribution.
