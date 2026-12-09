package com.cipherdeck;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Native chroot lifecycle and a strict allowlist for package installation/tool use. */
public final class CoreManager {
    private CoreManager() {}
    private static final Set<String> ALLOWED_PACKAGES = new HashSet<>(Arrays.asList(
            "ca-certificates", "curl", "dnsutils", "git", "iproute2", "iputils-ping",
            "net-tools", "nmap", "python3", "traceroute", "whois", "xfce4",
            "tigervnc-standalone-server", "tigervnc-common"
    ));

    public static File rootfs(Context c) { return new File(c.getFilesDir(), "debian-trixie-arm64"); }
    public static File archive(Context c) { return new File(c.getFilesDir(), "debian-rootfs-import.tar.gz"); }

    public static String status(Context c) {
        File root = rootfs(c);
        StringBuilder out = new StringBuilder();
        out.append("Root available: ").append(RootBridge.hasRoot() ? "yes" : "no / not granted").append('\n');
        out.append("Rootfs: ").append(root.exists() ? "present" : "not installed").append('\n');
        out.append("Path: ").append(root.getAbsolutePath()).append('\n');
        if (root.exists()) {
            out.append("Filesystem check: ").append(new File(root, "etc/debian_version").exists() ? "Debian metadata found" : "metadata missing").append('\n');
            RootBridge.Result m = RootBridge.run("grep -F " + RootBridge.quote(" " + new File(root,"proc").getAbsolutePath() + " ") + " /proc/mounts", 5000);
            out.append("Proc mount: ").append(m.ok() ? "mounted" : "not mounted");
        }
        return out.toString();
    }

    public static String importRootfs(Context context, InputStream input) {
        File archive = archive(context), root = rootfs(context);
        try {
            try (FileOutputStream out = new FileOutputStream(archive)) {
                byte[] buffer = new byte[64 * 1024]; int n;
                while ((n = input.read(buffer)) > 0) out.write(buffer, 0, n);
            }
            String safety = TarSafety.validateGzipTar(archive);
            if (!"OK".equals(safety)) return safety;
            String a = RootBridge.quote(archive.getAbsolutePath());
            String r = RootBridge.quote(root.getAbsolutePath());
            String cmd = "set -e; command -v tar >/dev/null 2>&1 || { echo 'Android tar is unavailable'; exit 3; }; " +
                    "mkdir -p " + r + "; tar -xzf " + a + " -C " + r + "; " +
                    "test -x " + RootBridge.quote(new File(root,"bin/bash").getAbsolutePath()) + " -o -x " + RootBridge.quote(new File(root,"usr/bin/bash").getAbsolutePath()) + "; " +
                    "test -f " + RootBridge.quote(new File(root,"etc/debian_version").getAbsolutePath()) + "; ARCH=$(chroot " + r + " /usr/bin/dpkg --print-architecture); [ \"$ARCH\" = arm64 ] || { echo \"Expected Debian arm64 rootfs, got $ARCH\"; exit 4; }; " +
                    "mkdir -p " + RootBridge.quote(new File(root,"proc").getAbsolutePath()) + " " + RootBridge.quote(new File(root,"sys").getAbsolutePath()) + " " + RootBridge.quote(new File(root,"dev/pts").getAbsolutePath()) + " " + RootBridge.quote(new File(root,"tmp").getAbsolutePath()) + "; " +
                    "chmod 1777 " + RootBridge.quote(new File(root,"tmp").getAbsolutePath()) + "; " +
                    "chown -R 0:0 " + r + "; echo 'Debian rootfs imported.'";
            RootBridge.Result result = RootBridge.run(cmd, 240_000);
            return result.output + (result.ok() ? "\nImport complete." : "\nImport failed with exit code " + result.exitCode);
        } catch (Exception e) { return "Import failed: " + e.getMessage(); }
        finally { try { input.close(); } catch (Exception ignored) {} }
    }

    public static String mount(Context c) {
        File root = rootfs(c);
        if (!root.exists()) return "Import a Debian ARM64 rootfs first.";
        String r = RootBridge.quote(root.getAbsolutePath());
        String cmd = "set -e; R=" + r + "; test -x \"$R/bin/bash\" -o -x \"$R/usr/bin/bash\"; " +
                "mkdir -p \"$R/proc\" \"$R/sys\" \"$R/dev/pts\" \"$R/run\" \"$R/tmp\"; " +
                "grep -F \" $R/proc \" /proc/mounts >/dev/null || mount -t proc proc \"$R/proc\"; " +
                "grep -F \" $R/sys \" /proc/mounts >/dev/null || mount --rbind /sys \"$R/sys\"; mount --make-rslave \"$R/sys\" 2>/dev/null || true; " +
                "grep -F \" $R/dev \" /proc/mounts >/dev/null || mount --rbind /dev \"$R/dev\"; mount --make-rslave \"$R/dev\" 2>/dev/null || true; " +
                "grep -F \" $R/dev/pts \" /proc/mounts >/dev/null || mount --bind /dev/pts \"$R/dev/pts\"; echo 'Mount complete.'";
        RootBridge.Result result = RootBridge.run(cmd, 30_000);
        return result.output + (result.ok() ? "" : "\nMount failed: " + result.exitCode + ". Kernel/SELinux support may be unavailable.");
    }

    public static String unmount(Context c) {
        File root = rootfs(c); String r = RootBridge.quote(root.getAbsolutePath());
        String cmd = "R=" + r + "; for p in dev/pts dev sys proc; do grep -F \" $R/$p \" /proc/mounts >/dev/null && umount -R \"$R/$p\" 2>/dev/null || true; done; echo 'Unmount attempted.'";
        RootBridge.Result result = RootBridge.run(cmd, 30_000);
        return result.output + (result.ok() ? "" : "\nUnmount returned " + result.exitCode);
    }

    public static String repair(Context c) {
        File root = rootfs(c); if (!root.exists()) return "No rootfs to repair.";
        String r = RootBridge.quote(root.getAbsolutePath());
        String cmd = "set -e; R=" + r + "; mkdir -p \"$R/proc\" \"$R/sys\" \"$R/dev/pts\" \"$R/run\" \"$R/tmp\" \"$R/var/tmp\"; chmod 1777 \"$R/tmp\" \"$R/var/tmp\"; " +
                "[ -f \"$R/etc/resolv.conf\" ] || printf 'nameserver 1.1.1.1\\nnameserver 9.9.9.9\\n' > \"$R/etc/resolv.conf\"; echo 'Basic repair complete.'";
        RootBridge.Result result = RootBridge.run(cmd, 30_000); return result.output;
    }

    public static String installSafePackages(Context c, String[] packages) {
        if (packages == null || packages.length == 0) return "Select at least one package.";
        for (String pkg : packages) if (!ALLOWED_PACKAGES.contains(pkg)) return "Package is not on the defensive allowlist: " + pkg;
        String root = RootBridge.quote(rootfs(c).getAbsolutePath());
        StringBuilder packageList = new StringBuilder(); for (String pkg : packages) { if (packageList.length() > 0) packageList.append(' '); packageList.append(pkg); } String joined = packageList.toString();
        String command = "chroot " + root + " /usr/bin/env -i HOME=/root PATH=/usr/sbin:/usr/bin:/sbin:/bin /bin/bash -lc " +
                RootBridge.quote("apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y " + joined);
        RootBridge.Result result = RootBridge.run(command, 600_000);
        return result.output + (result.ok() ? "\nPackage operation completed." : "\nPackage operation failed: " + result.exitCode);
    }

    public static String runNmapPrivateTarget(Context c, String target) {
        if (!NetworkAudit.isPrivateIPv4(target)) return "Target rejected. Enter an RFC1918 private IPv4 address.";
        File rootfs = rootfs(c);
        String root = RootBridge.quote(rootfs.getAbsolutePath());
        String nmap = "chroot " + root + " /usr/bin/env -i HOME=/root PATH=/usr/sbin:/usr/bin:/sbin:/bin /usr/bin/nmap " +
                "-sT -sV --top-ports 100 -T3 --reason --open --max-retries 1 --host-timeout 120s " + target;
        RootBridge.Result result = RootBridge.run(nmap, 150_000);
        return result.output + (result.timedOut ? "\nScan timed out." : "\nExit code: " + result.exitCode);
    }

    public static String startLocalVnc(Context c) {
        File rootfs = rootfs(c);
        if (!rootfs.exists()) return "Import a Debian rootfs first.";
        String root = RootBridge.quote(rootfs.getAbsolutePath());
        String command = "chroot " + root + " /usr/bin/env -i HOME=/root PATH=/usr/sbin:/usr/bin:/sbin:/bin /usr/bin/tigervncserver -localhost yes -geometry 1280x800 -depth 24 :1";
        RootBridge.Result result = RootBridge.run(command, 45_000);
        return result.output + (result.ok() ? "\nVNC display :1 requested on localhost only (TCP 5901)." : "\nVNC start failed: " + result.exitCode + ". Configure ~/.vnc password and xstartup inside Debian first.");
    }

    public static String stopLocalVnc(Context c) {
        File rootfs = rootfs(c);
        String root = RootBridge.quote(rootfs.getAbsolutePath());
        String command = "chroot " + root + " /usr/bin/env -i HOME=/root PATH=/usr/sbin:/usr/bin:/sbin:/bin /usr/bin/tigervncserver -kill :1";
        RootBridge.Result result = RootBridge.run(command, 20_000);
        return result.output + (result.ok() ? "\nVNC display :1 stopped." : "\nVNC stop returned " + result.exitCode);
    }

    public static String readOnlyPackageInventory(Context c) {
        File rootfs = rootfs(c);
        String command = "chroot " + RootBridge.quote(rootfs.getAbsolutePath()) +
                " /usr/bin/env -i HOME=/root PATH=/usr/sbin:/usr/bin:/sbin:/bin /usr/bin/dpkg-query -W -f='${binary:Package} ${Version}\\n'";
        RootBridge.Result result = RootBridge.run(command, 30_000);
        return result.output.isEmpty() ? "No package inventory returned. Check rootfs and mount state." : result.output;
    }
}
