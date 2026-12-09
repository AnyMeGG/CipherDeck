package com.cipherdeck;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.Locale;

/** Local evidence-file organiser; it does not crack, transmit, or process capture contents. */
public final class HandshakeStore {
    private HandshakeStore() {}
    public static File directory(Context c) { File f = new File(c.getFilesDir(), "evidence-library"); if (!f.exists()) f.mkdirs(); return f; }
    public static File importFile(Context c, InputStream in, String displayName) throws Exception {
        String clean = safeName(displayName);
        if (!(clean.toLowerCase(Locale.ROOT).endsWith(".cap") || clean.toLowerCase(Locale.ROOT).endsWith(".pcap") || clean.toLowerCase(Locale.ROOT).endsWith(".pcapng") || clean.toLowerCase(Locale.ROOT).endsWith(".hc22000")))
            throw new IllegalArgumentException("Supported evidence formats: .cap, .pcap, .pcapng, .hc22000");
        File dest = unique(directory(c), clean);
        try (InputStream input = in; FileOutputStream out = new FileOutputStream(dest)) {
            byte[] buffer = new byte[32 * 1024]; int n; while ((n=input.read(buffer)) > 0) out.write(buffer,0,n);
        }
        return dest;
    }
    public static File[] list(Context c) {
        File[] files = directory(c).listFiles(File::isFile);
        if (files == null) return new File[0];
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed()); return files;
    }
    public static boolean rename(Context c, File source, String newName) {
        String name = safeName(newName);
        if (name.isEmpty() || !source.getParentFile().equals(directory(c))) return false;
        File dest = new File(directory(c), name); return !dest.exists() && source.renameTo(dest);
    }
    public static void copyTo(File source, OutputStream out) throws Exception {
        try (FileInputStream in = new FileInputStream(source); OutputStream output = out) {
            byte[] buffer = new byte[32 * 1024]; int n; while ((n=in.read(buffer)) > 0) output.write(buffer,0,n);
        }
    }
    public static String describe(File file) {
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date(file.lastModified()));
        return file.getName() + "\n" + human(file.length()) + " • " + date;
    }
    private static File unique(File dir, String name) {
        File f = new File(dir,name); int i=1; while (f.exists()) { int dot=name.lastIndexOf('.'); String base=dot>0?name.substring(0,dot):name; String ext=dot>0?name.substring(dot):""; f=new File(dir,base+"_"+i+++ext); } return f;
    }
    public static String safeName(String name) {
        if (name == null) return "evidence";
        String clean = name.replaceAll("[^A-Za-z0-9._ -]", "_").replace("..", "_").trim();
        return clean.isEmpty() ? "evidence" : clean;
    }
    private static String human(long n) { if(n<1024)return n+" B"; if(n<1048576)return String.format(Locale.US,"%.1f KB",n/1024.0); return String.format(Locale.US,"%.1f MB",n/1048576.0); }
}
