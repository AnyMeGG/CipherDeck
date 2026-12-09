package com.cipherdeck;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/** Small, deliberately narrow bridge to the installed root manager's su binary. */
public final class RootBridge {
    private RootBridge() {}

    public static Result run(String command, long timeoutMs) {
        Process process = null;
        StringBuilder output = new StringBuilder();
        try {
            process = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
            final Process p = process;
            Thread reader = new Thread(() -> {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        synchronized (output) {
                            if (output.length() < 250_000) output.append(line).append('\n');
                        }
                    }
                } catch (Exception ignored) { }
            }, "CipherDeck-su-output");
            reader.setDaemon(true);
            reader.start();
            boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                return new Result(-1, output + "\nCommand timed out after " + timeoutMs + " ms.", true);
            }
            reader.join(1500);
            return new Result(process.exitValue(), output.toString(), false);
        } catch (Exception e) {
            if (process != null) process.destroyForcibly();
            return new Result(-1, "Root command failed: " + e.getMessage(), false);
        }
    }

    public static boolean hasRoot() {
        Result r = run("id", 8000);
        return r.exitCode == 0 && r.output.contains("uid=0");
    }

    public static String quote(String value) {
        return "'" + value.replace("'", "'\\''") + "'";
    }

    public static final class Result {
        public final int exitCode;
        public final String output;
        public final boolean timedOut;
        Result(int exitCode, String output, boolean timedOut) {
            this.exitCode = exitCode;
            this.output = output;
            this.timedOut = timedOut;
        }
        public boolean ok() { return exitCode == 0 && !timedOut; }
    }
}
