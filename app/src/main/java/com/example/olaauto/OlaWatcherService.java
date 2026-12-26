package com.example.olaauto;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.lang.reflect.Method;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import rikka.shizuku.Shizuku;

public class OlaWatcherService extends AccessibilityService {
    private long lastTapTime = 0;
    private static final Pattern FARE_PATTERN = Pattern.compile("₹\\s*(\\d+)");

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;

        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
        if (!prefs.getBoolean(MainActivity.KEY_ENABLED, true)) return;

        // ஒரே ட்ரிப்பை பலமுறை கிளிக் செய்வதைத் தடுக்க 2 வினாடி இடைவெளி
        if (System.currentTimeMillis() - lastTapTime < 2000) return;

        AccessibilityNodeInfo rootNode = getRootInActiveWindow();
        if (rootNode == null) return;

        int minFare = prefs.getInt(MainActivity.KEY_MIN_FARE, 100);
        checkOlaPopup(rootNode, minFare);
    }

    private void checkOlaPopup(AccessibilityNodeInfo root, int minFare) {
        // 1. திரையில் "ACCEPT" பட்டன் உள்ளதா எனத் தேடுதல்
        List<AccessibilityNodeInfo> acceptNodes = root.findAccessibilityNodeInfosByText("ACCEPT");
        if (acceptNodes == null || acceptNodes.isEmpty()) return;

        // 2. திரையில் "OLA" உள்ளதா என உறுதி செய்தல்
        List<AccessibilityNodeInfo> olaNodes = root.findAccessibilityNodeInfosByText("OLA");
        if (olaNodes == null || olaNodes.isEmpty()) return;

        // 3. ₹ தொகையைத் தேடிப் பிரித்தெடுத்தல்
        int fare = findFare(root);
        if (fare > minFare) {
            AccessibilityNodeInfo acceptBtn = acceptNodes.get(0);
            lastTapTime = System.currentTimeMillis();

            Rect bounds = new Rect();
            acceptBtn.getBoundsInScreen(bounds);
            int tapX = bounds.centerX();
            int tapY = bounds.centerY();

            // முதலில் Shizuku மூலம் நிஜத் தொடுதல் (Real Touch)
            boolean tapped = performShizukuTap(tapX, tapY);

            // Backup: Shizuku இயங்கவில்லை என்றால் Accessibility click மூலம் அழுத்தும்
            if (!tapped) {
                if (!acceptBtn.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    AccessibilityNodeInfo parent = acceptBtn.getParent();
                    if (parent != null) {
                        parent.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    }
                }
            }
        }
    }

    private boolean performShizukuTap(int x, int y) {
        try {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                Method newProcess = Shizuku.class.getDeclaredMethod(
                        "newProcess", String[].class, String[].class, String.class);
                newProcess.setAccessible(true);
                Process p = (Process) newProcess.invoke(
                        null,
                        new String[]{"input", "tap", String.valueOf(x), String.valueOf(y)},
                        null,
                        null
                );
                if (p != null) {
                    p.waitFor();
                    return true;
                }
            }
        } catch (Exception ignored) {}
        return false;
    }

    private int findFare(AccessibilityNodeInfo node) {
        if (node == null) return -1;
        CharSequence text = node.getText();
        if (text != null) {
            String str = text.toString();
            // "₹18/km" போன்றவற்றைத் தவிர்த்து மொத்தத் தொகையை ("₹75", "₹120") மட்டும் எடுத்தல்
            if (str.contains("₹") && !str.contains("/km")) {
                Matcher m = FARE_PATTERN.matcher(str);
                if (m.find()) {
                    try {
                        return Integer.parseInt(m.group(1));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            int val = findFare(node.getChild(i));
            if (val > 0) return val;
        }
        return -1;
    }

    @Override
    public void onInterrupt() {}
}
