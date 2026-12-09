# Security scope and operational limits

CipherDeck is intended for defensive inventory and authorised assessment. Its core safety properties are:

- Passive Wi-Fi and BLE discovery only.
- Private `/24` host discovery only; scan a network only with permission.
- Nmap is constrained to a single RFC1918 IPv4 target and a fixed TCP connect/service-detection profile.
- Web audit performs one HTTPS GET request and checks response headers; it does not crawl or inject payloads.
- Capture files are organised locally. The app does not crack them or transmit them.
- HID scripts are statically linted and never executed.
- USB devices are inventoried; gadget reconfiguration and HID emulation are unavailable.
- Root commands are fixed by application code. The terminal screen provides preset read-only diagnostics rather than free-form root Bash.
- VNC guidance requires localhost binding and a user-configured password. Do not expose VNC to untrusted networks.

Root access is powerful. Review the source before granting `su`. An Android vendor kernel may omit the mount, networking, Wi-Fi, or USB features a module needs. A successful root check does not guarantee chroot or external adapter support.
