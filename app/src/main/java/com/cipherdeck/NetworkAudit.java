
package com.cipherdeck;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public final class NetworkAudit {

    private NetworkAudit() {}

    public static String discoverLocalHosts(Context context) {

        ConnectivityManager cm =
                (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);

        if (cm == null) {
            return "Connectivity service unavailable.";
        }

        String ip = null;

        for (Network network : cm.getAllNetworks()) {

            NetworkCapabilities caps =
                    cm.getNetworkCapabilities(network);

            if (caps == null ||
                    !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                continue;
            }

            LinkProperties properties = cm.getLinkProperties(network);

            if (properties == null) continue;

            for (LinkAddress address : properties.getLinkAddresses()) {

                InetAddress inet = address.getAddress();

                if (inet instanceof Inet4Address) {
                    ip = inet.getHostAddress();
                    break;
                }
            }

            if (ip != null) break;
        }

        if (ip == null) {
            return "No active Wi-Fi IPv4 address found.";
        }

        if (!isPrivateIPv4(ip)) {
            return "Safety boundary: private IPv4 networks only. Address: " + ip;
        }

        String[] octets = ip.split("\\.");

        String prefix = octets[0] + "." +
                octets[1] + "." + octets[2] + ".";

        List<String> found =
                Collections.synchronizedList(new ArrayList<>());

        AtomicInteger checked = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(24);
        CountDownLatch latch = new CountDownLatch(254);

        for (int host = 1; host <= 254; host++) {

            final String candidate = prefix + host;

            pool.execute(() -> {

                try {

                    boolean alive = false;

                    try {
                        alive = InetAddress.getByName(candidate)
                                .isReachable(180);
                    } catch (Exception ignored) {}

                    List<Integer> open = new ArrayList<>();

                    for (int port : new int[]{
                            22, 80, 443, 445, 554, 8080
                    }) {

                        try (Socket socket = new Socket()) {

                            socket.connect(
                                    new InetSocketAddress(candidate, port),
                                    140
                            );

                            open.add(port);

                        } catch (Exception ignored) {}
                    }

                    if (alive || !open.isEmpty()) {

                        found.add(candidate +
                                (open.isEmpty()
                                        ? " reachable"
                                        : " TCP " + open));
                    }

                } finally {

                    checked.incrementAndGet();
                    latch.countDown();
                }
            });
        }

        try {
            latch.await(18, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        pool.shutdownNow();

        synchronized (found) {

            Collections.sort(found);

            return "Local address: " + ip +
                    "\nScan scope: " + prefix + "0/24" +
                    "\nChecked: " + checked.get() + "/254" +
                    "\n\n" +
                    (found.isEmpty()
                            ? "No responding hosts detected. ICMP filtering can hide live devices."
                            : join(found, "\n"));
        }
    }

    public static boolean isPrivateIPv4(String ip) {

        if (ip == null ||
                !ip.matches("(?:\\d{1,3}\\.){3}\\d{1,3}")) {
            return false;
        }

        String[] p = ip.split("\\.");

        int a, b, c, d;

        try {
            a = Integer.parseInt(p[0]);
            b = Integer.parseInt(p[1]);
            c = Integer.parseInt(p[2]);
            d = Integer.parseInt(p[3]);
        } catch (Exception e) {
            return false;
        }

        if (a > 255 || b > 255 || c > 255 || d > 255) {
            return false;
        }

        return a == 10 ||
                (a == 172 && b >= 16 && b <= 31) ||
                (a == 192 && b == 168);
    }

    private static String join(
            Iterable<String> values,
            String separator) {

        StringBuilder builder = new StringBuilder();

        for (String value : values) {

            if (builder.length() > 0) {
                builder.append(separator);
            }

            builder.append(value);
        }

        return builder.toString();
    }
}
