# CipherDeck

CipherDeck is a native Android defensive-security workspace prototype. It is written in Java, uses the Android platform APIs directly, and supports a privileged Debian Trixie ARM64 chroot through the standard `su` interface exposed by Magisk or KernelSU.

**This is source code, not a prebuilt APK.** The source has not been compiled in this environment because no Android SDK or Gradle installation is present. Build it in Android Studio or with the included Gradle bootstrap script.

## What is implemented

| Module | Implemented behavior |
|---|---|
| 1. Dashboard | Android/ABI/storage status, Wi-Fi/Bluetooth adapter status, root check, settings shortcuts |
| 2. WiFi Networks | Android Wi-Fi scan cache, SSID/BSSID/RSSI/frequency/security display, connection details |
| 3. Handshakes | Local `.cap`, `.pcap`, `.pcapng`, `.hc22000` file library, manual labels, rename and SAF export |
| 4. WhisperPair | Timed BLE advertisement discovery with device name/address/RSSI |
| 5. Local Network | Bounded private `/24` host discovery and common TCP service checks |
| 6. Nmap | Fixed `-sT -sV --top-ports 100` profile for one private IPv4 target |
| 7. Web Scanner | Single-request HTTPS security-header review |
| 8. Metasploit | Defensive package inventory and guidance; exploit console/payload generation not included |
| 9. HID Attacks | Static DuckyScript-like syntax linter; no HID event execution |
| 10. USB Arsenal | Android USB host device/interface inventory |
| 11. Arsenal | Fixed local defensive-check recipes and inventory actions |
| 12. GeoMac | CSV export of Wi-Fi observations and KML export of user-supplied coordinates |
| 13. MAC Changer | Read-only network-interface/MAC inventory and Android Wi-Fi settings shortcut |
| 14. VNC Desktop | XFCE/TigerVNC package installation and localhost-only setup guidance |
| 15. Terminal | Preset read-only Debian diagnostics; no arbitrary privileged shell input |
| 16. Core Manager | Root check, rootfs import, chroot mount/unmount/repair, allowlisted APT packages |

The app deliberately does **not** implement wireless deauthentication, handshake capture, WPS PIN attacks, connected-client extraction, BLE Fast Pair account-key operations, CVE exploitation, credential attacks, Metasploit exploit execution, payload generation, USB HID injection, USB gadget impersonation, arbitrary exploit dispatch, online capture upload, or unrestricted privileged Bash. These omissions are intentional safety boundaries, not unfinished attack controls.

## Build requirements

- Android Studio with a compatible Android Gradle Plugin 9.5.x installation
- JDK 17
- Android SDK Platform 36 and Build Tools 36.x
- Gradle 9.6.0 (the `gradlew` bootstrapper downloads it on first use; `curl` and `unzip` are required)

The version set follows the official [AGP 9.5.0 compatibility notes](https://developer.android.com/build/releases/gradle-plugin) and the current Google Play [target API requirement](https://developer.android.com/google/play/requirements/target-sdk), which requires API 36 for new submissions from 31 August 2026.

From this directory:

```sh
./gradlew assembleDebug
```

The APK, if the build succeeds, will be at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Open the `CipherDeck` directory in Android Studio for IDE sync and device deployment. There are no AndroidX or third-party runtime dependencies; the UI is built with platform views.

## Root and Debian setup

1. Root the device using a supported root manager. CipherDeck does not unlock the bootloader, install root, or bypass SELinux.
2. Grant the app's `su` request when the root manager asks. Root is required for chroot mounts and Debian tool execution.
3. On a **native ARM64 Linux host**, install `debootstrap` and run:

   ```sh
   ./scripts/build-debian-rootfs.sh
   ```

   This creates `debian-trixie-arm64.tar.gz`. The script refuses non-ARM64 hosts and does not use QEMU or emulation.
4. Transfer the archive to the Android device.
5. In CipherDeck, open **Core Manager → Import Debian ARM64 rootfs** and select the archive.
6. Mount the chroot filesystems. Install defensive packages from the app's allowlist.
7. Use **Nmap** only for hosts on networks you own or are authorised to assess.

The rootfs is extracted into app-private internal storage. Allow ample free space. Android kernel configuration, SELinux policy, mount namespaces, storage layout, and vendor ROM behavior can prevent chroot operation even when `su` works. Android 7+ is the declared minimum, but actual root/chroot/hardware feature support is device- and kernel-dependent.

## Permission behavior

Wi-Fi scan results are subject to Android OS restrictions and scan throttling. The app requests location permission for the Wi-Fi scan API. BLE scans use Nearby Devices on Android 12+ and location permission on older releases. Permissions are requested when a feature is used, not at first launch. The app does not request background location.

## Project structure

```text
CipherDeck/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/cipherdeck/
│       │   ├── MainActivity.java
│       │   ├── RootBridge.java
│       │   ├── CoreManager.java
│       │   ├── NetworkAudit.java
│       │   ├── WebAudit.java
│       │   ├── HandshakeStore.java
│       │   └── ScriptLinter.java
│       └── res/values/
├── docs/
├── scripts/
├── gradle/wrapper/gradle-wrapper.properties
├── LICENSE
├── README.md
├── build.gradle
└── settings.gradle
```

## License

GPL-3.0-only. See [`LICENSE`](LICENSE).
