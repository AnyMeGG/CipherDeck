# PentestDroid

A native Android cybersecurity and penetration-testing platform. Sixteen
integrated modules run on top of a Debian Trixie ARM64 userspace mounted
through a **native chroot**, with direct root access via **Magisk,
KernelSU or APatch**. No rootless fallbacks, no UML, no QEMU, no virtual
machines, no emulated hardware — every module drives real kernel
interfaces and real tools.

Licensed under **GPLv3** (see `LICENSE`).

> ⚠️ **Authorized use only.** Every active module (deauthentication, WPS,
> HID injection, Fast Pair probing, cracking) is gated behind an
> authorization dialog that requires a typed confirmation. You are
> responsible for complying with the law in your jurisdiction.

---

## Modules (16)

| # | Module | Highlights |
|---|--------|-----------|
| 01 | Dashboard | Root engine status, core mount state, wireless interface modes, storage, quick actions |
| 02 | WiFi Networks | AP discovery (iw scan + airodump-ng CSV), monitor-mode control, client tracking, gated deauth test, handshake capture, WPS (reaver) |
| 03 | Handshakes | SQLite capture library, hcxpcapngtool verification, hashcat 22000 export, local hashcat runs, OnlineHashCrack upload, share/export |
| 04 | WhisperPair | BLE Fast Pair scanner, GATT enumeration, account keys (AES-CMAC), account-data bloom check, CVE-2025-36911 behavioral probe, HFP/SCO routing |
| 05 | Local Network | Coroutine subnet sweep, ARP enrichment, TCP port scan with banners, TTL OS heuristics, vendor OUI lookup |
| 06 | Nmap | Full argument builder (profiles, timing, NSE), live streaming, XML report parsing, export |
| 07 | Web Scanner | Nuclei JSONL streaming, severity chips, finding details, JSON export, template updates |
| 08 | Metasploit | Persistent msfconsole, module browser (filesystem index), session helpers, msfvenom payload builder |
| 09 | HID Attacks | DuckyScript (Hak5 v1 + v3 REM_BLOCK/ATTACKMODE), US/DE/FR layouts, ConfigFS HID gadget target or local input dry-run, live logs |
| 10 | USB Arsenal | Linux ConfigFS gadget: HID / mass storage / RNDIS / ECM / ACM, VID-PID-serial identity, disk image create + loop mount, UDC takeover |
| 11 | Arsenal | Reusable tool database, target profiles, `{{VARIABLE}}` substitution, chroot/root dispatch, seed library, JSON import/export |
| 12 | GeoMac | GPS BSSID tagging, OpenStreetMap (Leaflet) visualization with handshake markers, KML/CSV export |
| 13 | MAC Changer | Randomize / keep-vendor / custom, revert permanent, link flap, persistent profiles + Magisk service.d boot script |
| 14 | VNC Desktop | TigerVNC + XFCE in the core, integrated RFB client (raw encoding, RGB565, touch pointer, key bar) |
| 15 | Terminal | Multi-tab live shells (root su + core bash), control-key bar (CTRL/ESC/arrows/^C/^D/^Z), paste, log export; tabs survive navigation |
| 16 | Core Manager | Bootstrap download, ext4 image factory, mount/unmount/repair, component manager (apt + special installers), storage & kernel report |

Plus **Settings** (all persistent configuration) and a global
**Stop-all-jobs** action backed by a foreground service.

## Integrated toolchain

Aircrack-ng · Hashcat · Nmap/NSE · Nuclei · Metasploit · Hydra ·
SearchSploit · TCPdump · DuckyScript · Linux ConfigFS · BLE/Fast Pair ·
OpenStreetMap · ip / macchanger · Bash + APT · XFCE · Debian Trixie ARM64.

## Native execution architecture

```
┌────────────────────────── Android ARM64 (root) ──────────────────────────┐
│  PentestDroid app (Kotlin, single activity + 16 module fragments)       │
│  ├─ RootShell: persistent su session, marker-delimited exit codes       │
│  ├─ ProcessRegistry + PentestService: live job control / notification   │
│  ├─ ChrootManager: loop-mount rootfs.img → bind proc/sys/dev/dev-pts    │
│  │                  → bind /sdcard → chroot exec with clean env         │
│  └─ ConfigFS/UDC, iw, ip, /proc, LocationManager, BluetoothLeScanner    │
├────────────────────────── Debian Trixie ARM64 ───────────────────────────┤
│  aircrack-ng · hashcat · nmap · nuclei · msf · hydra · tigervnc · xfce  │
│  (same kernel: wireless adapters, USB gadget functions, loop devices)   │
└───────────────────────────────────────────────────────────────────────────┘
```

* **Root is required.** The app refuses active operations without a `su`
  session and never ships a non-root fallback engine.
* **ARM64 only** — tools are installed as native ARM64 binaries inside the
  core; nothing is emulated.
* Targets **Android 7.0+** (`minSdk 24`); ConfigFS gadget control and the
  integrated VNC client work best on Android 9+.
* Works identically under Magisk and KernelSU (both provide `su`);
  APatch is detected as well. The MAC boot script installs into
  `/data/adb/service.d/`, honored by both managers.

## Building

```bash
# Android Studio Ladybug+ or CLI with JDK 17
./gradlew :app:assembleDebug          # APK at app/build/outputs/apk/debug/
```

* Gradle 8.7 wrapper (jar included), AGP 8.5.2, Kotlin 1.9.24.
* `compileSdk 34`, `targetSdk 34`, `minSdk 24`.
* Dependencies: AndroidX core/appcompat/material/recyclerview/lifecycle,
  kotlinx-coroutines. No heavy third-party SDKs.

## Bootstrapping the Debian core (first run)

1. Open **Core Manager**, confirm root is granted.
2. Obtain a Debian Trixie **ARM64** userspace, either:
   * an **ext4 image** (img mode, default) — create one with the built-in
     *Image Factory*, or
   * a **rootfs tarball** (`.tar.xz`) — set *dir* mode in Settings and use
     *Extract to dir* (needs `xz` on the device; otherwise unpack on a PC).
   The official Debian cloud images (`cloud.debian.org`, *genericcloud /
   generic arm64*) and the Kali NetHunter rootfs images both work; the URL
   field in Core Manager / Settings accepts whichever you choose.
3. Populate the image: mount it, download a base system (e.g.
   `debootstrap` from a second Linux box, or untar a trixie rootfs into
   `/sdcard/PentestDroid/core/`), then **Mount**.
4. Run **APT UPDATE**, then **VERIFY ALL** and install components —
   aircrack-ng, nmap, hcxtools, hashcat, tigervnc + xfce4, nuclei,
   metasploit are all one-tap installs through the component manager.
5. `nuclei -update-templates` once after install (Web Scanner button).

The core bind-mounts `/sdcard` at `/sdcard` so exports, captures and
reports share one location with the Android side
(`/sdcard/PentestDroid/{core,handshakes,output,msf,hid,arsenal}`).

## Hardware notes

* **Monitor mode** depends on the Wi-Fi driver and, in practice, on an
  external USB adapter that exposes monitor mode to the kernel (the same
  requirement as every native Android pentest platform). The dashboard
  shows per-interface modes detected through `iw`.
* **USB gadget** functions need a kernel with ConfigFS USB support
  (`/config/usb_gadget`); Core Manager reports available UDC controllers.
  Applying a gadget rewrites Android's own USB configuration — the app
  warns before doing so.
* **Fast Pair probing** needs a BLE-capable radio; GATT writes follow the
  Google Fast Pair service layout (0xFE2C / 0x1234 / 0x1235).

## Project layout

```
app/src/main/java/com/pentestdroid/
├── App.kt, MainActivity.kt
├── core/      RootShell, ChrootManager, ToolManager, PentestService,
│              ProcessRegistry, RootCheck, Prefs/StatusBus
├── data/      Models, Db (SQLite), ShareUtil + Uploader
├── perm/      Permissions
├── ui/        Ui toolkit, ConsoleView, ModuleFragment base
└── modules/   dashboard, wifi, handshakes, whisper, lan, nmap, webscan,
               msf, hid, usb, arsenal, geomac, macchanger, vnc, terminal,
               coremgr, settings
app/src/main/assets/
├── tools.json         component registry (apt packages + verifiers)
├── arsenal_seed.json  Arsenal seed tool library
├── scripts/           nuclei/msf installers, XFCE start/stop
├── web/map.html       OpenStreetMap + Leaflet page
└── ducky/*.dd         DuckyScript samples
```

## Legal

This software is provided for **lawful security testing, research and
education**. Operators are responsible for obtaining written authorization
before testing any system or network. The authors accept no liability for
misuse. GPLv3 — see `LICENSE`.
