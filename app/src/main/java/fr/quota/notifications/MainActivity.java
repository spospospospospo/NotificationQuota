package fr.quota.notifications;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.InputType;
import java.util.*;

public class MainActivity extends Activity {
    private LinearLayout list;
    private android.content.SharedPreferences prefs;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences(QuotaListenerService.PREFS, MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(24, 24, 24, 24);
        scroll.addView(page);

        TextView title = new TextView(this);
        title.setText("Notification Quota");
        title.setTextSize(25);
        title.setTypeface(null, Typeface.BOLD);
        page.addView(title);

        TextView intro = new TextView(this);
        intro.setText("Définis un maximum de notifications par jour pour chaque application. Au-delà, elles seront retirées jusqu'au lendemain.");
        intro.setTextSize(15);
        intro.setPadding(0, 12, 0, 16);
        page.addView(intro);

        Button access = new Button(this);
        access.setText("1. Autoriser l'accès aux notifications");
        access.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        page.addView(access);

        Button refresh = new Button(this);
        refresh.setText("2. Actualiser la liste des applications");
        refresh.setOnClickListener(v -> populate());
        page.addView(refresh);

        TextView note = new TextView(this);
        note.setText("Coche une application pour activer son quota. Mets 0 pour tout bloquer. Les changements sont enregistrés automatiquement.");
        note.setTextSize(13);
        note.setPadding(0, 12, 0, 12);
        page.addView(note);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        page.addView(list);

        setContentView(scroll);
        populate();
    }

    private void populate() {
        list.removeAllViews();
        PackageManager pm = getPackageManager();
        Intent launch = new Intent(Intent.ACTION_MAIN, null);
        launch.addCategory(Intent.CATEGORY_LAUNCHER);
        List<android.content.pm.ResolveInfo> apps = pm.queryIntentActivities(launch, 0);
        Map<String, android.content.pm.ResolveInfo> unique = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (android.content.pm.ResolveInfo ri : apps) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (!pkg.equals(getPackageName())) unique.put(pkg, ri);
        }

        for (Map.Entry<String, android.content.pm.ResolveInfo> entry : unique.entrySet()) {
            String pkg = entry.getKey();
            android.content.pm.ResolveInfo ri = entry.getValue();

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 8, 0, 8);

            ImageView icon = new ImageView(this);
            try { icon.setImageDrawable(pm.getApplicationIcon(pkg)); } catch (Exception ignored) {}
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(52, 52);
            ip.setMargins(0, 0, 12, 0);
            row.addView(icon, ip);

            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(this);
            name.setText(ri.loadLabel(pm).toString());
            name.setTextSize(16);
            name.setTypeface(null, Typeface.BOLD);
            details.addView(name);

            TextView sub = new TextView(this);
            sub.setText("Maximum par jour");
            sub.setTextSize(12);
            details.addView(sub);

            EditText quota = new EditText(this);
            quota.setInputType(InputType.TYPE_CLASS_NUMBER);
            quota.setSingleLine(true);
            quota.setText(String.valueOf(prefs.getInt(QuotaListenerService.limitKey(pkg), 10)));
            quota.setEms(3);
            quota.setHint("10");
            details.addView(quota);

            LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(0, -2, 1);
            row.addView(details, dp);

            Switch enabled = new Switch(this);
            enabled.setChecked(prefs.getBoolean(QuotaListenerService.enabledKey(pkg), false));
            row.addView(enabled);

            Runnable save = () -> {
                int n = 10;
                try { n = Integer.parseInt(quota.getText().toString()); } catch (Exception ignored) {}
                n = Math.max(0, Math.min(10000, n));
                prefs.edit()
                    .putInt(QuotaListenerService.limitKey(pkg), n)
                    .putBoolean(QuotaListenerService.enabledKey(pkg), enabled.isChecked())
                    .apply();
            };
            enabled.setOnCheckedChangeListener((b, checked) -> save.run());
            quota.setOnFocusChangeListener((v, hasFocus) -> { if (!hasFocus) save.run(); });
            quota.setOnEditorActionListener((v, action, event) -> { save.run(); quota.clearFocus(); return true; });

            list.addView(row);
            View divider = new View(this);
            divider.setBackgroundColor(0xFFE0E0E0);
            list.addView(divider, new LinearLayout.LayoutParams(-1, 1));
        }
    }
}
