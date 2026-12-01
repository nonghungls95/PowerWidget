package com.example.powerwidget;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private Button svcBtn;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences(PowerService.PREFS, MODE_PRIVATE);
        int pad = dp(16);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, pad, pad, pad);

        // 1. Trạng thái dịch vụ
        svcBtn = new Button(this);
        svcBtn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        col.addView(svcBtn);

        // Android 13+: xin quyền hiển thị thông báo
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);

        // Công tắc thông báo thường trực
        Switch swN = new Switch(this);
        swN.setText(R.string.notif_switch);
        swN.setChecked(prefs.getBoolean(PowerService.KEY_NOTIF, true));
        swN.setPadding(0, pad, 0, 0);
        swN.setOnCheckedChangeListener((v, on) -> {
            if (PowerService.instance != null) PowerService.instance.setNotif(on);
            else prefs.edit().putBoolean(PowerService.KEY_NOTIF, on).apply();
        });
        col.addView(swN);

        // 2. Thông báo thường trực (mặc định tắt)
        Switch swN = new Switch(this);
        swN.setText(R.string.notif_switch);
        swN.setChecked(prefs.getBoolean(PowerService.KEY_NOTIF, false));
        swN.setPadding(0, pad, 0, 0);
        swN.setOnCheckedChangeListener((v, on) -> {
            if (on && Build.VERSION.SDK_INT >= 33 && checkSelfPermission(
                    "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            if (PowerService.instance != null) PowerService.instance.setNotif(on);
            else prefs.edit().putBoolean(PowerService.KEY_NOTIF, on).apply();
        });
        col.addView(swN);

        // 3. Công tắc nút nổi
        Switch sw = new Switch(this);
        sw.setText(R.string.float_switch);
        sw.setChecked(prefs.getBoolean(PowerService.KEY_FLOAT, false));
        sw.setPadding(0, pad, 0, pad);
        sw.setOnCheckedChangeListener((v, on) -> {
            if (PowerService.instance != null) PowerService.instance.setFloat(on);
            else prefs.edit().putBoolean(PowerService.KEY_FLOAT, on).apply();
        });
        col.addView(sw);

        // 4. Ánh xạ phím
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.actions, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        String[] keys = {"vu", "vd", "pw"};
        int[] keyNames = {R.string.vol_up, R.string.vol_down, R.string.power_key};
        String[] gestures = {"s", "d", "l"};
        int[] gestureNames = {R.string.g_single, R.string.g_double, R.string.g_long};

        for (int k = 0; k < keys.length; k++) {
            TextView head = new TextView(this);
            head.setText(keyNames[k]);
            head.setTypeface(null, Typeface.BOLD);
            head.setTextSize(16);
            head.setPadding(0, pad, 0, dp(4));
            col.addView(head);
            if (keys[k].equals("pw")) {
                TextView note = new TextView(this);
                note.setText(R.string.power_key_note);
                note.setTextSize(12);
                col.addView(note);
            }

            for (int g = 0; g < gestures.length; g++) {
                final String pref = keys[k] + "_" + gestures[g];
                LinearLayout row = new LinearLayout(this);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);

                TextView label = new TextView(this);
                label.setText(gestureNames[g]);
                row.addView(label, new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1));

                Spinner sp = new Spinner(this);
                sp.setAdapter(adapter);
                sp.setSelection(prefs.getInt(pref, Actions.NONE));
                sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                        prefs.edit().putInt(pref, pos).apply();
                    }
                    @Override public void onNothingSelected(AdapterView<?> p) {}
                });
                row.addView(sp, new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f));
                col.addView(row);
            }
        }

        ScrollView sv = new ScrollView(this);
        sv.addView(col);
        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        svcBtn.setText(PowerService.instance != null ? R.string.svc_on : R.string.svc_off);
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
