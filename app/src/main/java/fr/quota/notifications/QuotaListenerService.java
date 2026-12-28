package fr.quota.notifications;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import android.content.SharedPreferences;

public class QuotaListenerService extends NotificationListenerService {
    public static final String PREFS = "notification_quota_settings";

    public static String enabledKey(String pkg) { return "enabled_" + pkg; }
    public static String limitKey(String pkg) { return "limit_" + pkg; }
    private String countKey(String pkg) { return "count_" + pkg; }
    private String dayKey(String pkg) { return "day_" + pkg; }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.getPackageName() == null) return;
        String pkg = sbn.getPackageName();
        if (pkg.equals(getPackageName())) return;

        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!p.getBoolean(enabledKey(pkg), false)) return;

        String today = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        String savedDay = p.getString(dayKey(pkg), "");
        int count = savedDay.equals(today) ? p.getInt(countKey(pkg), 0) : 0;
        int limit = Math.max(0, p.getInt(limitKey(pkg), 10));

        count++;
        p.edit().putString(dayKey(pkg), today).putInt(countKey(pkg), count).apply();

        // The first 'limit' notifications remain visible. Later ones are immediately dismissed.
        if (count > limit) {
            try { cancelNotification(sbn.getKey()); } catch (Exception ignored) {}
        }
    }
}
