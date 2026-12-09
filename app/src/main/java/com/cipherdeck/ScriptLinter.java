package com.cipherdeck;

import java.util.Locale;

/** Static DuckyScript-like syntax review. It never emits HID events or runs scripts. */
public final class ScriptLinter {
    private ScriptLinter() {}
    public static String lint(String source) {
        if (source == null || source.trim().isEmpty()) return "Paste a script to analyse.";
        StringBuilder out = new StringBuilder("Static script review (not executed)\n\n");
        String[] lines = source.split("\\R", -1);
        int accepted = 0, unknown = 0, flagged = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || line.startsWith("REM") || line.startsWith("//")) continue;
            String head = line.split("\\s+", 2)[0].toUpperCase(Locale.ROOT);
            if (head.equals("STRING") || head.equals("DELAY") || head.equals("DEFAULT_DELAY") ||
                head.equals("ENTER") || head.equals("TAB") || head.equals("SPACE") || head.equals("ESC") ||
                head.equals("BACKSPACE") || head.equals("UPARROW") || head.equals("DOWNARROW") ||
                head.equals("LEFTARROW") || head.equals("RIGHTARROW") || head.equals("CTRL") ||
                head.equals("ALT") || head.equals("SHIFT") || head.equals("GUI") || head.equals("WINDOWS")) {
                accepted++;
            } else {
                unknown++;
                out.append("Line ").append(i + 1).append(": unrecognised command ").append(head).append('\n');
            }
            if (line.matches("(?i).*(POWERSHELL|CMD\\.EXE|FORMAT|DISKPART|REG ADD|NET USER|DOWNLOAD|INVOKE-EXPRESSION).*")) {
                flagged++;
                out.append("Line ").append(i + 1).append(": review carefully; may invoke a shell, alter the system, or retrieve remote content.\n");
            }
        }
        out.append("\nRecognised lines: ").append(accepted).append("\nUnknown lines: ").append(unknown)
                .append("\nFlagged lines: ").append(flagged)
                .append("\n\nThis is a heuristic linter. It does not validate device-specific firmware syntax and never executes input.");
        return out.toString();
    }
}
