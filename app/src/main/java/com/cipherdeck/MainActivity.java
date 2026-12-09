package com.cipherdeck;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.NetworkInterface;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * CipherDeck: native Android defensive-security workspace.
 * The app deliberately exposes a small set of bounded audit operations rather than
 * arbitrary privileged shell execution or exploitation controls.
 */
public class MainActivity extends Activity {
    private static final int REQ_ROOTFS = 100;
    private static final int REQ_EVIDENCE = 101;
    private static final int REQ_EXPORT_EVIDENCE = 102;
    private static final int REQ_EXPORT_CSV = 103;
    private static final int REQ_EXPORT_KML = 104;
    private static final int REQ_PERMS = 220;

    private static final int BG = Color.rgb(11,16,23);
    private static final int SURFACE = Color.rgb(18,27,38);
    private static final int SURFACE2 = Color.rgb(24,36,51);
    private static final int ACCENT = Color.rgb(71,215,177);
    private static final int TEXT = Color.rgb(234,241,247);
    private static final int MUTED = Color.rgb(146,163,181);
    private static final int BORDER = Color.rgb(38,53,72);

    private final String[] modules = {
            "Dashboard", "WiFi Networks", "Handshakes", "WhisperPair", "Local Network", "Nmap",
            "Web Scanner", "Metasploit", "HID Attacks", "USB Arsenal", "Arsenal", "GeoMac",
            "MAC Changer", "VNC Desktop", "Terminal", "Core Manager"
    };
    private int selectedModule = 0;
    private LinearLayout page;
    private TextView footer;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newFixedThreadPool(4);
    private final Map<String, EditText> fields = new HashMap<>();
    private final List<TextView> navButtons = new ArrayList<>();
    private final List<String> bleLines = Collections.synchronizedList(new ArrayList<>());
    private BluetoothLeScanner bleScanner;
    private ScanCallback bleCallback;
    private File pendingEvidenceExport;
    private String pendingTextExport = "";
    private String pendingTextExportMime = "text/csv";
    private String pendingTextExportName = "cipherdeck-export.csv";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        renderShell();
        renderModule(0);
    }

    @Override protected void onDestroy() {
        stopBleScan();
        worker.shutdownNow();
        super.onDestroy();
    }

    private void renderShell() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
            return insets;
        });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(20), dp(16), dp(20), dp(12));
        TextView brand = text("CIPHERDECK", 20, ACCENT, true);
        brand.setLetterSpacing(0.12f);
        TextView sub = text("ANDROID SECURITY WORKSPACE  /  LOCAL-FIRST", 10, MUTED, true);
        header.addView(brand);
        header.addView(sub);
        root.addView(header);

        HorizontalScrollView navScroll = new HorizontalScrollView(this);
        navScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout nav = new LinearLayout(this);
        navButtons.clear();
        nav.setPadding(dp(12), dp(4), dp(12), dp(10));
        nav.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < modules.length; i++) {
            final int index = i;
            TextView chip = text(modules[i], 12, TEXT, true);
            chip.setPadding(dp(14), dp(10), dp(14), dp(10));
            chip.setBackground(round(i == selectedModule ? SURFACE2 : SURFACE, BORDER, 18));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(dp(4), 0, dp(4), 0);
            nav.addView(chip, lp);
            navButtons.add(chip);
            chip.setOnClickListener(v -> renderModule(index));
        }
        navScroll.addView(nav);
        root.addView(navScroll);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(10), dp(16), dp(22));
        scroll.addView(page);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        footer = text("ENGINE: native Android  •  ROOT: not checked  •  CHROOT: not installed", 10, MUTED, false);
        footer.setPadding(dp(16), dp(10), dp(16), dp(12));
        root.addView(footer);
        setContentView(root);
    }

    private void renderModule(int index) {
        selectedModule = index;
        for (int i=0; i<navButtons.size(); i++) navButtons.get(i).setBackground(round(i == selectedModule ? SURFACE2 : SURFACE, BORDER, 18));
        page.removeAllViews();
        fields.clear();
        addTitle(modules[index], moduleSubtitle(index));
        switch (index) {
            case 0: dashboard(); break;
            case 1: wifiNetworks(); break;
            case 2: handshakes(); break;
            case 3: whisperPair(); break;
            case 4: localNetwork(); break;
            case 5: nmap(); break;
            case 6: webScanner(); break;
            case 7: metasploit(); break;
            case 8: hidAttacks(); break;
            case 9: usbArsenal(); break;
            case 10: arsenal(); break;
            case 11: geoMac(); break;
            case 12: macChanger(); break;
            case 13: vncDesktop(); break;
            case 14: terminal(); break;
            case 15: coreManager(); break;
        }
        footer.setText("MODULE " + String.format(Locale.US, "%02d", index + 1) + "/16  •  ANDROID " + Build.VERSION.RELEASE + "  •  " + Build.SUPPORTED_ABIS[0]);
    }

    private String moduleSubtitle(int i) {
        String[] descriptions = {
                "Live device, privilege and environment health.", "Passive wireless survey using Android's public Wi-Fi APIs.",
                "Local evidence-file organisation and export.", "Bluetooth LE discovery without pairing exploitation.",
                "Bounded discovery on the device's private /24 network.", "Restricted Nmap service review for private IPv4 targets.",
                "Single-request HTTP security-header inspection.", "Exploit console and payload-generation workflows are excluded.",
                "Static DuckyScript syntax review, never HID execution.", "USB host inventory and interface metadata.",
                "Reusable defensive checks and system inventory.", "Observed BSSID records and user-supplied map coordinates.",
                "Read-only interface inventory; Android controls Wi-Fi MAC privacy.", "Local desktop package readiness and secure VNC guidance.",
                "Preset diagnostic console without arbitrary privileged shell input.", "Debian Trixie ARM64 chroot lifecycle and package management."
        };
        return descriptions[i];
    }

    private void dashboard() {
        addCard("SYSTEM STATUS", "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\nABI: " + join(Arrays.asList(Build.SUPPORTED_ABIS), ", ") +
                "\nStorage available: " + human(new File(getFilesDir().getAbsolutePath()).getFreeSpace()) +
                "\nWi-Fi adapter: " + wifiAdapterStatus() + "\nBluetooth adapter: " + bluetoothStatus());
        addAction("Check root privilege", "Request the standard Magisk / KernelSU su grant and display the result.", () -> runTask("Root check", () -> {
            RootBridge.Result r = RootBridge.run("id; command -v chroot; command -v mount", 10_000);
            return "Root: " + (r.ok() && r.output.contains("uid=0") ? "granted" : "not available") + "\n" + r.output;
        }));
        addAction("Refresh environment", "Read-only device, network and chroot status.", () -> runTask("Environment status", () ->
                "Android: " + Build.VERSION.RELEASE + " / API " + Build.VERSION.SDK_INT +
                "\nABI: " + join(Arrays.asList(Build.SUPPORTED_ABIS), ", ") + "\nWi-Fi: " + wifiAdapterStatus() +
                "\nBluetooth: " + bluetoothStatus() + "\n\n" + CoreManager.status(this)));
        addAction("Open Android Wi-Fi settings", "Manage connectivity and Android's per-network privacy settings.", () -> startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        addAction("Open app permissions", "Review nearby-device and location permissions.", () -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:" + getPackageName()))));
        addNotice("Execution policy", "Root access is used only for fixed lifecycle and allowlisted diagnostic tasks. There is no general-purpose privileged command field.");
    }

    private void wifiNetworks() {
        addNotice("Passive survey only", "This module lists nearby access-point broadcasts and connection metadata. It does not deauthenticate clients, capture handshakes, enumerate connected clients, or test WPS PINs.");
        addAction("Scan nearby access points", "Uses WifiManager scan results. Android may rate-limit scans or require location permission.", () -> scanWifi());
        addAction("Show current connection", "SSID, BSSID, RSSI, frequency and local IPv4 address.", () -> showCurrentWifi());
        addOutput("wifi-output", "Run a survey to display access-point observations.");
    }

    private void scanWifi() {
        if (!hasWifiPermission()) { requestWifiPermission(); setOutput("wifi-output", "Grant the requested location permission, then run the scan again."); return; }
        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        if (wm == null || !wm.isWifiEnabled()) { setOutput("wifi-output", "Wi-Fi is disabled or unavailable."); return; }
        try {
            boolean started = wm.startScan();
            setOutput("wifi-output", started ? "Scan requested. Waiting for Android's scan cache…" : "Android declined a new scan. Displaying cached results where available.");
            handler.postDelayed(() -> {
                try {
                    List<android.net.wifi.ScanResult> results = wm.getScanResults();
                    StringBuilder out = new StringBuilder("Access points: ").append(results.size()).append("\n\n");
                    int count = 0;
                    for (android.net.wifi.ScanResult r : results) {
                        if (count++ >= 35) { out.append("\n… display capped at 35 observations."); break; }
                        out.append(r.SSID == null || r.SSID.isEmpty() ? "<hidden>" : r.SSID)
                                .append("\n  BSSID: ").append(r.BSSID)
                                .append("  RSSI: ").append(r.level).append(" dBm")
                                .append("  Channel freq: ").append(r.frequency).append(" MHz")
                                .append("\n  Security: ").append(securityLabel(r.capabilities)).append("\n\n");
                    }
                    setOutput("wifi-output", out.toString());
                } catch (SecurityException e) { setOutput("wifi-output", "Permission denied: " + e.getMessage()); }
            }, started ? 1800 : 250);
        } catch (SecurityException e) { setOutput("wifi-output", "Wi-Fi scan permission missing: " + e.getMessage()); }
    }

    private void showCurrentWifi() {
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            if (wm == null) { setOutput("wifi-output", "Wi-Fi service unavailable."); return; }
            android.net.wifi.WifiInfo info = wm.getConnectionInfo();
            String ssid = info.getSSID();
            setOutput("wifi-output", "SSID: " + ssid + "\nBSSID: " + info.getBSSID() + "\nRSSI: " + info.getRssi() +
                    " dBm\nFrequency: " + info.getFrequency() + " MHz\nLink speed: " + info.getLinkSpeed() + " Mbps\nIP: " +
                    ((info.getIpAddress() == 0) ? "not assigned" : intToIp(info.getIpAddress())));
        } catch (SecurityException e) { setOutput("wifi-output", "Permission denied: " + e.getMessage()); }
    }

    private void handshakes() {
        addNotice("Evidence organiser", "Import capture files you already possess (.cap, .pcap, .pcapng, .hc22000), add manual SSID/BSSID labels, rename and export them. No cracking, online upload or credential recovery is provided.");
        addAction("Import evidence file", "Select one local evidence file with Android's document picker.", () -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("*/*"); i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, REQ_EVIDENCE);
        });
        addAction("Refresh evidence library", "Show locally stored files, size and timestamp.", this::renderEvidenceList);
        renderEvidenceList();
    }

    private void renderEvidenceList() {
        addOutput("evidence-output", "Evidence library: " + HandshakeStore.list(this).length + " file(s).\nSelect a file below to rename or export.");
        for (File f : HandshakeStore.list(this)) {
            String meta = getSharedPreferences("evidence-metadata", MODE_PRIVATE).getString(f.getName(), "Labels: not supplied");
            LinearLayout card = card();
            card.addView(text(HandshakeStore.describe(f), 13, TEXT, true));
            card.addView(text(meta, 11, MUTED, false));
            rowButton(card, "Rename", () -> promptRenameEvidence(f));
            rowButton(card, "Export", () -> createEvidenceExport(f));
            page.addView(card);
        }
    }

    private void promptRenameEvidence(File f) {
        EditText input = new EditText(this); input.setSingleLine(true); input.setText(f.getName());
        new AlertDialog.Builder(this).setTitle("Rename evidence").setView(input)
                .setNegativeButton("Cancel", null).setPositiveButton("Save", (d,w) -> {
                    String old=f.getName();
                    if (HandshakeStore.rename(this,f,input.getText().toString())) {
                        String meta=getSharedPreferences("evidence-metadata",MODE_PRIVATE).getString(old,"");
                        getSharedPreferences("evidence-metadata",MODE_PRIVATE).edit().remove(old).putString(new File(HandshakeStore.directory(this),HandshakeStore.safeName(input.getText().toString())).getName(),meta).apply();
                        renderModule(2);
                    } else toast("Rename failed. Check the name and file state.");
                }).show();
    }

    private void createEvidenceExport(File f) {
        pendingEvidenceExport=f;
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT); i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("application/octet-stream");
        i.putExtra(Intent.EXTRA_TITLE,f.getName()); startActivityForResult(i,REQ_EXPORT_EVIDENCE);
    }

    private void whisperPair() {
        addNotice("BLE discovery only", "Scans advertisements and displays device names, addresses and RSSI. Fast Pair account-key operations, CVE exploitation and HFP call/audio injection are not implemented.");
        addAction("Start 15-second BLE scan", "Requires Bluetooth and Nearby Devices permission on modern Android.", this::startBleScan);
        addAction("Stop BLE scan", "Stops the active platform scanner.", this::stopBleScan);
        addOutput("ble-output", "No BLE scan has been run.");
    }

    private void startBleScan() {
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT}, REQ_PERMS);
            setOutput("ble-output", "Grant Nearby Devices permission, then start the scan again."); return;
        }
        if (Build.VERSION.SDK_INT <= 30 && checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_PERMS);
            setOutput("ble-output", "Grant location permission, then start the scan again."); return;
        }
        try {
            BluetoothManager manager=(BluetoothManager)getSystemService(BLUETOOTH_SERVICE);
            BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
            if(adapter==null || !adapter.isEnabled()){setOutput("ble-output","Bluetooth is unavailable or disabled.");return;}
            bleScanner=adapter.getBluetoothLeScanner(); if(bleScanner==null){setOutput("ble-output","BLE scanner unavailable.");return;}
            bleLines.clear();
            bleCallback=new ScanCallback(){
                @Override public void onScanResult(int callbackType, ScanResult result){
                    String name="unknown";
                    try { if(result.getScanRecord()!=null && result.getScanRecord().getDeviceName()!=null) name=result.getScanRecord().getDeviceName(); } catch(Exception ignored){}
                    String line=name+"  •  "+result.getDevice().getAddress()+"  •  "+result.getRssi()+" dBm";
                    synchronized(bleLines){if(!bleLines.contains(line)&&bleLines.size()<100)bleLines.add(line);}
                    setOutput("ble-output","BLE observations: "+bleLines.size()+"\n\n"+join(bleLines, "\n"));
                }
                @Override public void onScanFailed(int errorCode){setOutput("ble-output","BLE scan failed, code "+errorCode);}
            };
            bleScanner.startScan(bleCallback);
            setOutput("ble-output","Scanning for 15 seconds…\n\nNo pairing or connection is attempted.");
            handler.postDelayed(this::stopBleScan,15000);
        }catch(SecurityException e){setOutput("ble-output","Bluetooth permission error: "+e.getMessage());}
    }

    private void stopBleScan() {
        try { if(bleScanner!=null && bleCallback!=null) bleScanner.stopScan(bleCallback); }
        catch(Exception ignored){}
        bleScanner=null; bleCallback=null;
    }

    private void localNetwork() {
        addNotice("Scope guard", "Discovery is limited to the phone's current RFC1918 Wi-Fi /24 subnet. Only scan networks you own or are explicitly authorised to assess.");
        addAction("Discover local hosts", "Bounded ping and common TCP service checks across at most 254 private addresses.", () -> {
            if (!hasWifiPermission()) { requestWifiPermission(); setOutput("lan-output","Grant location permission and retry."); return; }
            new AlertDialog.Builder(this).setTitle("Authorised network discovery")
                    .setMessage("This checks the phone's current private Wi-Fi /24. Confirm that you own or are authorised to assess this network.")
                    .setNegativeButton("Cancel",null).setPositiveButton("Scan",(d,w)->{
                        setOutput("lan-output","Scanning local private /24… this may take up to 18 seconds.");
                        runTask("LAN discovery", () -> NetworkAudit.discoverLocalHosts(this), "lan-output");
                    }).show();
        });
        addAction("Open Android network settings", "Inspect the connected network and router information.", () -> startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        addOutput("lan-output", "No local network scan has been run.");
    }

    private void nmap() {
        addNotice("Restricted Nmap profile", "Runs an ordinary TCP connect + service-version review against one private RFC1918 IPv4 address. Custom NSE scripts, exploit scripts, broad internet targets and arbitrary Nmap arguments are deliberately unavailable.");
        addInput("nmap-target", "Private target IPv4 (example: 192.168.1.20)", InputType.TYPE_CLASS_TEXT);
        addAction("Run safe Nmap profile", "Requires root and an imported, mounted Debian ARM64 environment with nmap installed.", () -> {
            String target=value("nmap-target").trim();
            if(!NetworkAudit.isPrivateIPv4(target)){toast("Enter a valid private RFC1918 IPv4 address.");return;}
            new AlertDialog.Builder(this).setTitle("Authorised scan confirmation")
                    .setMessage("Confirm that you own or have written permission to scan " + target + ".")
                    .setNegativeButton("Cancel",null).setPositiveButton("Run scan",(d,w)->runTask("Nmap scan",()->CoreManager.runNmapPrivateTarget(this,target),"nmap-output")).show();
        });
        addOutput("nmap-output", "Nmap output will appear here.");
    }

    private void webScanner() {
        addNotice("Passive web review", "Makes one GET request and reviews response security headers. No crawling, fuzzing, injection payloads, authentication guessing or exploit templates.");
        addInput("web-url", "https://example.org", InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        addAction("Inspect HTTP security headers", "Single host, one request, bounded timeouts.", () -> {
            String url=value("web-url").trim();
            if(url.isEmpty()){toast("Enter an HTTP or HTTPS URL.");return;}
            runTask("Web header audit",()->WebAudit.inspect(url),"web-output");
        });
        addOutput("web-output", "Web audit output will appear here.");
    }

    private void metasploit() {
        addNotice("Not provided", "Metasploit console, exploit execution, session control, msfvenom payload creation and credential attack tooling are intentionally outside this defensive app's scope.");
        addAction("Review installed Debian packages", "Read-only package inventory. Useful for checking which defensive tools are present.", () -> runTask("Package inventory", () -> CoreManager.readOnlyPackageInventory(this)));
        addTextBlock("Safer workflow", "Use the Web Scanner for passive response-header checks, Nmap's bounded private-target profile for service inventory, and the Core Manager's allowlisted package maintenance for system upkeep.");
    }

    private void hidAttacks() {
        addNotice("Analysis, not injection", "This screen performs static syntax linting only. It never sends keyboard events, executes DuckyScript, configures a USB HID gadget or types into another device.");
        EditText script=new EditText(this); script.setTextColor(TEXT); script.setHintTextColor(MUTED); script.setHint("REM Example\nDELAY 500\nSTRING example"); script.setGravity(Gravity.TOP|Gravity.START);
        script.setMinLines(6); script.setPadding(dp(12),dp(10),dp(12),dp(10)); script.setBackground(round(SURFACE2,BORDER,12));
        page.addView(script,new LinearLayout.LayoutParams(-1,dp(150)));
        addButton("Lint script syntax",()->setOutput("hid-output",ScriptLinter.lint(script.getText().toString())));
        addOutput("hid-output","Lint results appear here. Input is never executed.");
    }

    private void usbArsenal() {
        addNotice("USB host inventory", "Lists USB devices attached to this Android host. USB gadget mode changes, HID emulation, mass-storage impersonation and network gadget configuration are not exposed.");
        addAction("Refresh USB inventory", "Read-only UsbManager device and interface information.", this::showUsbInventory);
        addOutput("usb-output","Loading USB inventory…");
        showUsbInventory();
    }

    private void showUsbInventory() {
        UsbManager manager=(UsbManager)getSystemService(USB_SERVICE);
        if(manager==null){setOutput("usb-output","USB service unavailable.");return;}
        StringBuilder out=new StringBuilder("USB devices: ").append(manager.getDeviceList().size()).append("\n\n");
        for(UsbDevice d:manager.getDeviceList().values()){
            out.append(d.getDeviceName()).append("\nVendor ID: ").append(d.getVendorId()).append("  Product ID: ").append(d.getProductId())
                    .append("\nDevice class: ").append(d.getDeviceClass()).append("  Interfaces: ").append(d.getInterfaceCount()).append("\n\n");
        }
        if(manager.getDeviceList().isEmpty())out.append("No USB host devices detected.");
        if(findOutputView(page,"usb-output") == null) addOutput("usb-output",out.toString()); else setOutput("usb-output",out.toString());
    }

    private void arsenal() {
        addNotice("Defensive recipe library", "Reusable local checks only. The dispatch table is fixed in the app and does not accept arbitrary shell text or exploit modules.");
        addAction("Network interface inventory", "List interfaces and addresses from the native Android runtime.", () -> runTask("Interface inventory", () -> interfaceInventory()));
        addAction("Root/chroot health check", "Verify root availability and Debian rootfs metadata.", () -> runTask("Core health", () -> CoreManager.status(this)));
        addAction("Debian package inventory", "Read-only package listing from the managed chroot.", () -> runTask("Package inventory", () -> CoreManager.readOnlyPackageInventory(this)));
        addTextBlock("Reusable checks", "• Interface and address inventory\n• Root and mount status\n• Installed Debian package inventory\n• Local subnet host discovery\n• HTTP security-header review");
    }

    private void geoMac() {
        addNotice("Evidence mapping", "The app records BSSID and signal observations from Android's scan cache. It does not query third-party Wi-Fi geolocation databases or infer a person's location. Add coordinates only when you have a legitimate survey location.");
        addAction("Export observed Wi-Fi records as CSV", "Exports SSID, BSSID, frequency, signal and timestamp.", this::prepareWifiCsv);
        addInput("geo-lat", "Latitude (optional)", InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        addInput("geo-lon", "Longitude (optional)", InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        addAction("Create KML survey point", "Creates a simple user-supplied location point in Google Earth / OpenStreetMap-compatible KML workflow.", this::prepareKml);
        addAction("Open coordinate in OpenStreetMap", "Opens the manually supplied coordinates in the public OpenStreetMap map viewer.", this::openOsm);
        addOutput("geo-output","No export has been prepared.");
    }

    private void prepareWifiCsv() {
        if(!hasWifiPermission()){requestWifiPermission();setOutput("geo-output","Grant location permission and retry.");return;}
        try{
            WifiManager wm=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);
            StringBuilder csv=new StringBuilder("timestamp,ssid,bssid,rssi_dbm,frequency_mhz,security\n");
            String ts=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",Locale.US).format(new Date());
            for(android.net.wifi.ScanResult r:wm.getScanResults())csv.append(csv(ts)).append(',').append(csv(r.SSID)).append(',').append(csv(r.BSSID)).append(',').append(r.level).append(',').append(r.frequency).append(',').append(csv(securityLabel(r.capabilities))).append('\n');
            pendingTextExport=csv.toString();pendingTextExportMime="text/csv";pendingTextExportName="cipherdeck-wifi-survey.csv";
            createTextExport(REQ_EXPORT_CSV,pendingTextExportMime,pendingTextExportName);
            setOutput("geo-output","CSV export prepared from "+wm.getScanResults().size()+" observations.");
        }catch(Exception e){setOutput("geo-output","Export failed: "+e.getMessage());}
    }

    private void openOsm() {
        try {
            double lat=Double.parseDouble(value("geo-lat")); double lon=Double.parseDouble(value("geo-lon"));
            if(lat < -90 || lat > 90 || lon < -180 || lon > 180) throw new IllegalArgumentException("Coordinates out of range");
            String url="https://www.openstreetmap.org/?mlat="+lat+"&mlon="+lon+"#map=17/"+lat+"/"+lon;
            startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(url)));
        } catch(Exception e) { toast("Enter valid latitude and longitude first."); }
    }

    private void prepareKml() {
        try{
            double lat=Double.parseDouble(value("geo-lat"));double lon=Double.parseDouble(value("geo-lon"));
            if(lat < -90 || lat > 90 || lon < -180 || lon > 180)throw new IllegalArgumentException("Coordinates out of range");
            pendingTextExport="<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<kml xmlns=\"http://www.opengis.net/kml/2.2\"><Document><Placemark><name>CipherDeck survey point</name><Point><coordinates>"+lon+","+lat+",0</coordinates></Point></Placemark></Document></kml>";
            pendingTextExportMime="application/vnd.google-earth.kml+xml";pendingTextExportName="cipherdeck-survey-point.kml";
            createTextExport(REQ_EXPORT_KML,pendingTextExportMime,pendingTextExportName);
        }catch(Exception e){toast("Enter valid latitude and longitude first.");}
    }

    private void createTextExport(int request,String mime,String name){
        Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime);i.putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,request);
    }

    private void macChanger() {
        addNotice("Android MAC privacy", "This is a read-only interface viewer. Android and the Wi-Fi driver manage per-network randomized MAC addresses; forcing interface MAC changes can break connectivity and is not exposed here.");
        addAction("Inspect network interfaces", "Reads interface name, state, hardware address and IPs where Android permits access.", () -> runTask("Network interfaces", () -> interfaceInventory()));
        addAction("Open Wi-Fi settings", "Android exposes per-network privacy / randomized MAC settings in system UI.", () -> startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)));
    }

    private void vncDesktop() {
        addNotice("Local desktop environment", "The chroot can host XFCE and TigerVNC. Remote VNC access is not exposed by this app; the intended setup is localhost-only with a password configured inside Debian.");
        addAction("Install XFCE and TigerVNC packages", "Uses the Core Manager's package allowlist. The first install can take several minutes.", () -> runTask("Desktop package install", () -> CoreManager.installSafePackages(this,new String[]{"xfce4","tigervnc-standalone-server","tigervnc-common"})));
        addAction("Start localhost-only VNC display :1", "Starts the configured TigerVNC server on loopback (TCP 5901). A VNC password and XFCE xstartup must already be configured.", () -> runTask("Start local VNC", () -> CoreManager.startLocalVnc(this)));
        addAction("Stop VNC display :1", "Stops the managed local VNC display.", () -> runTask("Stop local VNC", () -> CoreManager.stopLocalVnc(this)));
        addTextBlock("Setup notes", "1. Import and mount a Debian Trixie ARM64 rootfs.\n2. Install XFCE and TigerVNC from this screen.\n3. In a trusted Debian administration environment, configure a strong VNC password and an XFCE session.\n4. Bind TigerVNC to localhost only (for example, -localhost yes).\n5. Connect using a trusted local VNC viewer. Never expose port 5901 directly to an untrusted network.");
    }

    private void terminal() {
        addNotice("Diagnostic console", "Runs a fixed set of read-only commands inside the imported Debian chroot. Arbitrary Bash, interactive root shells, network attack commands and free-form command entry are not enabled.");
        String[][] commands={{"Kernel and userspace","uname -a"},{"IP addresses","ip -brief address"},{"Routes","ip route"},{"Listening sockets","ss -lntup"},{"Disk usage","df -h"},{"Installed packages","dpkg-query -W -f='${binary:Package} ${Version}\\n'"}};
        for(String[] cmd:commands){final String label=cmd[0],command=cmd[1];addAction(label,"Run read-only diagnostic: "+command,()->runTask(label,()->runChrootDiagnostic(command),"terminal-output"));}
        addOutput("terminal-output","Choose a diagnostic above.");
    }

    private String runChrootDiagnostic(String command){
        if(!command.equals("uname -a")&&!command.equals("ip -brief address")&&!command.equals("ip route")&&!command.equals("ss -lntup")&&!command.equals("df -h")&&!command.startsWith("dpkg-query -W"))return "Command not allowlisted.";
        String root=RootBridge.quote(CoreManager.rootfs(this).getAbsolutePath());
        RootBridge.Result r=RootBridge.run("chroot "+root+" /usr/bin/env -i HOME=/root PATH=/usr/sbin:/usr/bin:/sbin:/bin /bin/bash -lc "+RootBridge.quote(command),30000);
        return r.output+"\nExit code: "+r.exitCode;
    }

    private void coreManager() {
        addNotice("Native chroot only", "No QEMU, virtual machines, emulation or rootless execution engine. Root is required for mount operations. Import an official Debian Trixie ARM64 debootstrap tar.gz archive built for your device.");
        addAction("Check Core Manager status", "Verify su, rootfs metadata and proc mount state.", () -> runTask("Core status", () -> CoreManager.status(this), "core-output"));
        addAction("Import Debian ARM64 rootfs (.tar.gz)", "Select a trusted rootfs archive. Extraction is performed through su into app-private internal storage.", () -> {
            Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,REQ_ROOTFS);
        });
        addAction("Mount chroot filesystems", "Bind /proc, /sys, /dev and /dev/pts into the Debian rootfs.", () -> runTask("Mount rootfs", () -> CoreManager.mount(this), "core-output"));
        addAction("Unmount chroot filesystems", "Release bind mounts before Android shutdown or storage maintenance.", () -> runTask("Unmount rootfs", () -> CoreManager.unmount(this), "core-output"));
        addAction("Repair basic rootfs layout", "Recreate common runtime directories and resolv.conf if absent.", () -> runTask("Repair rootfs", () -> CoreManager.repair(this), "core-output"));
        addAction("Install defensive packages", "Installs allowlisted utilities: Nmap, curl, DNS tools, iproute2, Python, Git and XFCE.", () -> runTask("Install packages", () -> CoreManager.installSafePackages(this,new String[]{"ca-certificates","curl","dnsutils","iproute2","iputils-ping","nmap","python3","whois"}), "core-output"));
        addAction("List installed packages", "Read-only package inventory.", () -> runTask("Package inventory", () -> CoreManager.readOnlyPackageInventory(this), "core-output"));
        addOutput("core-output", "Core Manager output appears here.");
        addTextBlock("Rootfs build reference", "On an ARM64 Linux host: debootstrap --arch=arm64 --foreign --variant=minbase trixie rootfs https://deb.debian.org/debian; then run the debootstrap second stage inside the rootfs and create a .tar.gz archive. Only import a rootfs image from a source you trust.");
    }

    private void runTask(String label, java.util.concurrent.Callable<String> task) { runTask(label,task,null); }
    private void runTask(String label, java.util.concurrent.Callable<String> task, String outputId) {
        final String id=outputId;
        if(id!=null)setOutput(id,label+" running…");
        worker.submit(()->{
            String result;
            try{result=task.call();}catch(Exception e){result=label+" failed: "+e.getClass().getSimpleName()+": "+e.getMessage();}
            final String display=result;
            runOnUiThread(()->{if(id!=null)setOutput(id,display);else showResult(label,display);});
        });
    }

    private void showResult(String title,String body){
        new AlertDialog.Builder(this).setTitle(title).setMessage(body.length()>12000?body.substring(0,12000)+"\n…output truncated":body).setPositiveButton("Close",null).show();
    }

    private String interfaceInventory(){
        StringBuilder out=new StringBuilder();
        try{
            Enumeration<NetworkInterface> interfaces=NetworkInterface.getNetworkInterfaces();
            while(interfaces!=null&&interfaces.hasMoreElements()){
                NetworkInterface n=interfaces.nextElement();out.append(n.getName()).append("  ").append(n.isUp()?"UP":"DOWN").append("  ").append(n.isLoopback()?"loopback":"").append('\n');
                byte[] mac=n.getHardwareAddress();if(mac!=null){StringBuilder m=new StringBuilder();for(byte b:mac)m.append(String.format(Locale.US,"%02X:",b));if(m.length()>0)m.setLength(m.length()-1);out.append("  MAC: ").append(m).append('\n');}
                Enumeration<java.net.InetAddress> addresses=n.getInetAddresses();while(addresses.hasMoreElements())out.append("  IP: ").append(addresses.nextElement().getHostAddress()).append('\n');
                out.append('\n');
            }
        }catch(Exception e){return "Interface inventory failed: "+e.getMessage();}
        return out.length()==0?"No interfaces found.":out.toString();
    }

    private void addTitle(String title,String subtitle){
        TextView t=text(title,23,TEXT,true);t.setPadding(0,dp(4),0,dp(4));page.addView(t);
        TextView s=text(subtitle,12,MUTED,false);s.setPadding(0,0,0,dp(14));page.addView(s);
    }
    private void addNotice(String title,String body){
        LinearLayout c=card();c.setBackground(round(SURFACE2,ACCENT,14));
        c.addView(text(title,13,ACCENT,true));c.addView(text(body,12,TEXT,false));page.addView(c);
    }
    private void addCard(String title,String body){LinearLayout c=card();c.addView(text(title,12,ACCENT,true));c.addView(text(body,13,TEXT,false));page.addView(c);}
    private void addTextBlock(String title,String body){LinearLayout c=card();c.addView(text(title,13,TEXT,true));c.addView(text(body,12,MUTED,false));page.addView(c);}
    private void addAction(String title,String subtitle,Runnable action){
        LinearLayout c=card();TextView t=text(title,14,TEXT,true);c.addView(t);c.addView(text(subtitle,11,MUTED,false));
        Button b=button("Run  ›",action);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,dp(42));bp.topMargin=dp(9);c.addView(b,bp);page.addView(c);
    }
    private void addButton(String label,Runnable action){Button b=button(label,action);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(44));p.topMargin=dp(10);p.bottomMargin=dp(10);page.addView(b,p);}
    private void rowButton(LinearLayout card,String label,Runnable action){Button b=button(label,action);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(38));p.topMargin=dp(6);card.addView(b,p);}
    private Button button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setTextColor(BG);b.setAllCaps(false);b.setTextSize(12);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setBackground(round(ACCENT,ACCENT,10));b.setOnClickListener(v->action.run());return b;}
    private LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setPadding(dp(14),dp(13),dp(14),dp(13));c.setBackground(round(SURFACE,BORDER,14));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);c.setLayoutParams(p);return c;}
    private void addInput(String id,String hint,int inputType){LinearLayout c=card();EditText e=new EditText(this);e.setSingleLine(true);e.setTextColor(TEXT);e.setHintTextColor(MUTED);e.setHint(hint);e.setInputType(inputType);e.setPadding(dp(12),dp(8),dp(12),dp(8));e.setBackground(round(SURFACE2,BORDER,10));c.addView(e,new LinearLayout.LayoutParams(-1,dp(48)));fields.put(id,e);page.addView(c);}
    private String value(String id){EditText e=fields.get(id);return e==null?"":e.getText().toString();}
    private void addOutput(String id,String value){LinearLayout c=card();TextView label=text("OUTPUT",10,ACCENT,true);c.addView(label);TextView out=text(value,11,TEXT,false);out.setTypeface(Typeface.MONOSPACE);out.setTextIsSelectable(true);out.setTag(id);out.setPadding(0,dp(7),0,0);c.addView(out);page.addView(c);}
    private void setOutput(String id,String value){runOnUiThread(()->{findOutput(page,id,value);});}
    private TextView findOutputView(LinearLayout parent,String id){for(int i=0;i<parent.getChildCount();i++){View v=parent.getChildAt(i);if(v instanceof TextView&&id.equals(v.getTag()))return (TextView)v;if(v instanceof LinearLayout){TextView found=findOutputView((LinearLayout)v,id);if(found!=null)return found;}}return null;}
    private void findOutput(LinearLayout parent,String id,String value){TextView found=findOutputView(parent,id);if(found!=null)found.setText(value);}
    private TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.DEFAULT,bold?Typeface.BOLD:Typeface.NORMAL);t.setLineSpacing(dp(2),1f);return t;}
    private GradientDrawable round(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;}
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}

    private String wifiAdapterStatus(){try{WifiManager w=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);return w==null?"unavailable":(w.isWifiEnabled()?"enabled":"disabled");}catch(Exception e){return "restricted";}}
    private String bluetoothStatus(){try{BluetoothManager m=(BluetoothManager)getSystemService(BLUETOOTH_SERVICE);BluetoothAdapter a=m==null?null:m.getAdapter();return a==null?"unavailable":(a.isEnabled()?"enabled":"disabled");}catch(Exception e){return "restricted";}}
    private boolean hasWifiPermission(){return Build.VERSION.SDK_INT<23||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    private void requestWifiPermission(){if(Build.VERSION.SDK_INT>=23)requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION},REQ_PERMS);}
    private String securityLabel(String c){if(c==null)return "unknown";if(c.contains("WPA3"))return "WPA3";if(c.contains("WPA2"))return "WPA2";if(c.contains("WPA"))return "WPA";if(c.contains("WEP"))return "WEP (legacy)";if(c.contains("ESS"))return "Open / unknown";return c;}
    private String intToIp(int value){return (value&0xff)+"."+((value>>8)&0xff)+"."+((value>>16)&0xff)+"."+((value>>24)&0xff);}
    private String human(long n){if(n<1024)return n+" B";if(n<1048576)return String.format(Locale.US,"%.1f KB",n/1024.0);if(n<1073741824)return String.format(Locale.US,"%.1f MB",n/1048576.0);return String.format(Locale.US,"%.1f GB",n/1073741824.0);}
    private String csv(String s){if(s==null)s="";return "\""+s.replace("\"","\"\"")+"\"";}
    private static String join(Iterable<String> values,String separator){StringBuilder b=new StringBuilder();for(String v:values){if(b.length()>0)b.append(separator);b.append(v);}return b.toString();}

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults){super.onRequestPermissionsResult(requestCode,permissions,grantResults);if(requestCode==REQ_PERMS){boolean granted=grantResults.length>0;for(int r:grantResults)granted &= r==PackageManager.PERMISSION_GRANTED;toast(granted?"Permission granted. Repeat the requested action.":"Permission not granted. The feature remains unavailable.");}}

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);if(resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        android.net.Uri uri=data.getData();
        if(requestCode==REQ_ROOTFS){
            runTask("Import Debian rootfs",()->{InputStream in=getContentResolver().openInputStream(uri);if(in==null)return "Could not open selected archive.";return CoreManager.importRootfs(this,in);},"core-output");
        }else if(requestCode==REQ_EVIDENCE){
            runTask("Import evidence",()->{
                String name=displayName(uri);InputStream in=getContentResolver().openInputStream(uri);if(in==null)return "Could not open selected file.";
                File f=HandshakeStore.importFile(this,in,name);runOnUiThread(()->promptEvidenceLabels(f));return "Imported locally: "+f.getName()+"\nSize: "+human(f.length());
            });
        }else if(requestCode==REQ_EXPORT_EVIDENCE){
            File f=pendingEvidenceExport;if(f!=null)runTask("Export evidence",()->{OutputStream out=getContentResolver().openOutputStream(uri);if(out==null)return "Could not open export destination.";HandshakeStore.copyTo(f,out);return "Exported "+f.getName();});
        }else if(requestCode==REQ_EXPORT_CSV||requestCode==REQ_EXPORT_KML){
            String contents=pendingTextExport;runTask("Export survey",()->{try(OutputStream out=getContentResolver().openOutputStream(uri)){if(out==null)return "Could not open export destination.";out.write(contents.getBytes(java.nio.charset.StandardCharsets.UTF_8));return "Exported "+pendingTextExportName;}catch(Exception e){return "Export failed: "+e.getMessage();}});
        }
    }

    private String displayName(android.net.Uri uri){
        String result=uri.getLastPathSegment();
        try(android.database.Cursor c=getContentResolver().query(uri,new String[]{android.provider.OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst()){int i=c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);if(i>=0)result=c.getString(i);}
        }catch(Exception ignored){}
        return result==null?"evidence.cap":result;
    }

    private void promptEvidenceLabels(File file){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(8),dp(4),dp(8),0);
        EditText essid=new EditText(this);essid.setSingleLine(true);essid.setHint("ESSID / network label (optional)");
        EditText bssid=new EditText(this);bssid.setSingleLine(true);bssid.setHint("BSSID (optional)");
        box.addView(essid);box.addView(bssid);
        new AlertDialog.Builder(this).setTitle("Evidence labels").setMessage("These labels are manual notes; the file is not parsed.").setView(box)
                .setNegativeButton("Skip",(d,w)->renderModule(2)).setPositiveButton("Save labels",(d,w)->{
                    String meta="ESSID: "+emptyDash(essid.getText().toString())+"\nBSSID: "+emptyDash(bssid.getText().toString());
                    getSharedPreferences("evidence-metadata",MODE_PRIVATE).edit().putString(file.getName(),meta).apply();renderModule(2);
                }).show();
    }
    private String emptyDash(String s){return s==null||s.trim().isEmpty()?"not supplied":s.trim();}
}
