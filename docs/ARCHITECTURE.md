# Architecture

## Android layer

`MainActivity` owns the native navigation shell and the 16 module surfaces. Platform service access remains in the Android process: Wi-Fi, BLE, USB host inventory, network interfaces, permissions, SAF import/export, and the UI.

## Privileged layer

`RootBridge` invokes only the `su -c` entry point. `CoreManager` builds fixed commands for rootfs import, bind mounts, unmounting, basic repair, APT allowlist installation, package inventory, and the restricted Nmap profile. User-entered strings are not passed as shell commands. Nmap targets are validated as RFC1918 IPv4 addresses and the profile is fixed in source.

## Debian userspace

The app imports a user-supplied Debian Trixie ARM64 `.tar.gz` built on a native ARM64 Linux system. It does not download or bootstrap the distribution itself. Chroot operations use the device's native kernel and `chroot`; no VM, emulator, QEMU, or rootless runner is included.

## Persistence

Evidence files are stored under the app's private `files/evidence-library` directory. Labels are kept in app-private SharedPreferences. Export uses Android's Storage Access Framework so the user chooses the destination.

## Execution boundaries

The app exposes no arbitrary shell field. A small read-only command allowlist is available in the diagnostic console. Tool packages are installed from an explicit allowlist. Offensive exploit frameworks and credential/payload workflows are not installed or dispatched.
