package com.example.olaauto;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OlaNotificationService extends NotificationListenerService {
    private static final Pattern FARE_PATTERN = Pattern.compile("₹\\s*(\\d+)");

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;

        SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
        if (!prefs.getBoolean(MainActivity.KEY_ENABLED, true)) return;

        String pkg = sbn.getPackageName();
        // Ola Partner notification மட்டும் சரிபார்த்தல்
        if (pkg == null || !pkg.toLowerCase().contains("ola")) return;

        Notification notification = sbn.getNotification();
        if (notification == null || notification.extras == null) return;

        Bundle extras = notification.extras;
        CharSequence title = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT);

        String combined = (title != null ? title.toString() : "") + " " +
                          (text != null ? text.toString() : "") + " " +
                          (bigText != null ? bigText.toString() : "");

        if (combined.contains("₹") && !combined.contains("/km")) {
            Matcher m = FARE_PATTERN.matcher(combined);
            if (m.find()) {
                try {
                    int fare = Integer.parseInt(m.group(1));
                    int minFare = prefs.getInt(MainActivity.KEY_MIN_FARE, 100);
                    if (fare > minFare && notification.contentIntent != null) {
                        notification.contentIntent.send();
                    }
                } catch (Exception ignored) {}
            }
        }
    }
}
