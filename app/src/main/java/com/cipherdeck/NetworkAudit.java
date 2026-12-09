package com.cipherdeck;

import android.content.Context;
import android.net.wifi.DhcpInfo;
import android.net.wifi.WifiManager;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Bounded private-LAN discovery. Only the local /24 RFC1918 network is accepted. */
public final class NetworkAudit {
    private NetworkAudit() {}

    public static String discoverLocalHosts(Context context) {
        WifiManager wm = (WifiManager) context.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wm == null || !wm.isWifiEnabled()) return "Wi-Fi is disabled or unavailable.";
        DhcpInfo dhcp = wm.getDhcpInfo();
        if (dhcp == null || dhcp.ipAddress == 0) return "No Wi-Fi IPv4 lease is available.";
        String ip = intToIp(dhcp.ipAddress);
        String[] octets = ip.split("\\.");
        if (octets.length != 4) return "Could not determine the local IPv4 network.";
        int a = Integer.parseInt(octets[0]), b = Integer.parseInt(octets[1]);
        if (!(a == 10 || (a == 172 && b >= 16 && b <= 31) || (a == 192 && b == 168)))
            return "Safety boundary: this tool scans RFC1918 private IPv4 networks only. Current address: " + ip;
        String prefix = octets[0] + "." + octets[1] + "." + octets[2] + ".";
        List<String> found = new ArrayList<>();
        AtomicInteger checked = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(24);
        CountDownLatch latch = new CountDownLatch(254);
        for (int host = 1; host <= 254; host++) {
            final String candidate = prefix + host;
            pool.execute(() -> {
                try {
                    boolean alive = false;
                    try { alive = InetAddress.getByName(candidate).isReachable(180); } catch (Exception ignored) { }
                    List<Integer> open = new ArrayList<>();
                    for (int port : new int[]{22, 80, 443, 445, 554, 8080}) {
                        try (Socket socket = new Socket()) {
                            socket.connect(new InetSocketAddress(candidate, port), 140);
                            open.add(port);
                        } catch (Exception ignored) { }
                    }
                    if (alive || !open.isEmpty()) {
                        synchronized (found) { found.add(candidate + (open.isEmpty() ? "  reachable" : "  TCP " + open)); }
                    }
                } finally {
                    checked.incrementAndGet();
                    latch.countDown();
                }
            });
        }
        try { latch.await(18, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        pool.shutdownNow();
        synchronized (found) {
            java.util.Collections.sort(found);
            return "Local address: " + ip + "\nScan scope: " + prefix + "0/24\nChecked: " + checked.get() + "/254\n\n" +
                    (found.isEmpty() ? "No responding hosts detected. ICMP filtering can hide live devices." : join(found, "\n"));
        }
    }

    public static boolean isPrivateIPv4(String ip) {
        if (ip == null || !ip.matches("(?:\\d{1,3}\\.){3}\\d{1,3}")) return false;
        String[] p = ip.split("\\.");
        int a, b, c, d;
        try { a=Integer.parseInt(p[0]); b=Integer.parseInt(p[1]); c=Integer.parseInt(p[2]); d=Integer.parseInt(p[3]); }
        catch (Exception e) { return false; }
        if (a>255||b>255||c>255||d>255) return false;
        return a==10 || (a==172 && b>=16 && b<=31) || (a==192 && b==168);
    }

    private static String join(Iterable<String> values,String separator) { StringBuilder b=new StringBuilder(); for(String v:values){if(b.length()>0)b.append(separator);b.append(v);} return b.toString(); }
    private static String intToIp(int value) {
        return (value & 0xff) + "." + ((value >> 8) & 0xff) + "." + ((value >> 16) & 0xff) + "." + ((value >> 24) & 0xff);
    }
}
