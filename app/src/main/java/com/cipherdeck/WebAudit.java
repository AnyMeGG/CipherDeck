package com.cipherdeck;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/** Passive, single-request HTTP security-header review. No crawling or injection. */
public final class WebAudit {
    private WebAudit() {}
    private static final List<String> HEADERS = Arrays.asList(
            "Content-Security-Policy", "Strict-Transport-Security", "X-Content-Type-Options",
            "Referrer-Policy", "Permissions-Policy", "Cross-Origin-Opener-Policy"
    );

    public static String inspect(String rawUrl) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(rawUrl.trim());
            if (!("https".equalsIgnoreCase(url.getProtocol())))
                return "HTTPS URLs only. Cleartext HTTP is blocked by the app network policy.";
            if (url.getUserInfo() != null) return "URLs containing embedded credentials are rejected.";
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(7000);
            connection.setReadTimeout(7000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("User-Agent", "CipherDeck-Defensive-Audit/0.1");
            int code = connection.getResponseCode();
            StringBuilder out = new StringBuilder("Target: ").append(url.getProtocol()).append("://").append(url.getHost())
                    .append("\nHTTP status: ").append(code).append("\n\nSecurity headers:\n");
            Map<String, List<String>> fields = connection.getHeaderFields();
            for (String header : HEADERS) {
                String value = connection.getHeaderField(header);
                out.append(value == null ? "[MISSING] " : "[present] ").append(header);
                if (value != null) out.append(": ").append(value.length() > 180 ? value.substring(0,180) + "…" : value);
                out.append('\n');
            }
            String server = connection.getHeaderField("Server");
            if (server != null) out.append("\nServer banner: ").append(server);
            String powered = connection.getHeaderField("X-Powered-By");
            if (powered != null) out.append("\nX-Powered-By: ").append(powered);
            out.append("\n\nNote: header presence is not proof of security. Review values and application behavior manually.");
            return out.toString();
        } catch (Exception e) {
            return "Web audit failed: " + e.getClass().getSimpleName() + ": " + e.getMessage();
        } finally { if (connection != null) connection.disconnect(); }
    }
}
