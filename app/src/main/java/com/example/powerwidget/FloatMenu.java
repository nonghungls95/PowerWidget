package com.example.powerwidget;

import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Nút nổi kiểu AssistiveTouch – dùng TYPE_ACCESSIBILITY_OVERLAY nên không cần quyền "hiển thị trên ứng dụng khác". */
class FloatMenu {
    private static final int[] MENU_ITEMS = {
            Actions.LOCK, Actions.POWER, Actions.HOME,
            Actions.BACK, Actions.RECENTS, Actions.NOTIFICATIONS,
            Actions.SCREENSHOT, Actions.VOL_UP, Actions.VOL_DOWN };

    private final PowerService svc;
    private final WindowManager wm;
    private final float density;
    private ImageView btn;
    private View menu;

    FloatMenu(PowerService s) {
        svc = s;
        wm = (WindowManager) s.getSystemService(android.content.Context.WINDOW_SERVICE);
        density = s.getResources().getDisplayMetrics().density;
    }

    private int dp(int v) { return (int) (v * density); }

    private GradientDrawable rounded(int color, int radiusDp, boolean oval) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(oval ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
        d.setColor(color);
        if (!oval) d.setCornerRadius(dp(radiusDp));
        d.setStroke(dp(1), 0x33FFFFFF);
        return d;
    }

    private WindowManager.LayoutParams params(int w, int h) {
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        return lp;
    }

    void show() {
        if (btn != null) return;
        btn = new ImageView(svc);
        btn.setImageResource(android.R.drawable.ic_menu_add);
        btn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        btn.setBackground(rounded(0xBB222222, 0, true));
        btn.setAlpha(0.85f);

        WindowManager.LayoutParams lp = params(dp(48), dp(48));
        lp.x = dp(16); lp.y = dp(200);
        btn.setOnTouchListener(new View.OnTouchListener() {
            final int slop = ViewConfiguration.get(svc).getScaledTouchSlop();
            float dx, dy, sx, sy;
            @Override public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        sx = e.getRawX(); sy = e.getRawY();
                        dx = lp.x - sx;   dy = lp.y - sy;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        lp.x = (int) (e.getRawX() + dx);
                        lp.y = (int) (e.getRawY() + dy);
                        wm.updateViewLayout(btn, lp);
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (Math.abs(e.getRawX() - sx) < slop && Math.abs(e.getRawY() - sy) < slop)
                            toggleMenu();
                        return true;
                }
                return false;
            }
        });
        wm.addView(btn, lp);
    }

    void hide() {
        hideMenu();
        if (btn != null) { wm.removeView(btn); btn = null; }
    }

    private void toggleMenu() { if (menu == null) showMenu(); else hideMenu(); }

    /** Một ô trong lưới: icon to + nhãn nhỏ, nền bo tròn riêng, cách nhau 6dp. */
    private View cell(String icon, String label, Runnable onClick) {
        LinearLayout c = new LinearLayout(svc);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER);
        c.setBackground(rounded(0xFF3A3A3A, 14, false));
        c.setClickable(true);

        TextView ic = new TextView(svc);
        ic.setText(icon);
        ic.setTextSize(26);
        ic.setTextColor(Color.WHITE);
        ic.setGravity(Gravity.CENTER);
        c.addView(ic);

        TextView tv = new TextView(svc);
        tv.setText(label);
        tv.setTextSize(11);
        tv.setTextColor(0xFFDDDDDD);
        tv.setGravity(Gravity.CENTER);
        tv.setMaxLines(1);
        tv.setPadding(dp(4), dp(2), dp(4), 0);
        c.addView(tv);

        c.setOnClickListener(v -> onClick.run());
        return c;
    }

    private void showMenu() {
        String[] labels = svc.getResources().getStringArray(R.array.actions);
        String[] icons  = svc.getResources().getStringArray(R.array.action_icons);

        FrameLayout root = new FrameLayout(svc);
        root.setBackgroundColor(0x88000000);
        root.setOnClickListener(v -> hideMenu());

        GridLayout grid = new GridLayout(svc);
        grid.setColumnCount(3);
        grid.setBackground(rounded(0xF0202020, 22, false));
        grid.setPadding(dp(10), dp(10), dp(10), dp(10));

        int size = dp(84), gap = dp(6);
        for (int a : MENU_ITEMS) {
            View v = cell(icons[a], labels[a], () -> {
                hideMenu();
                // chờ menu biến mất rồi mới thực hiện (tránh chụp luôn menu)
                btn.postDelayed(() -> svc.act(a), 150);
            });
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = size; glp.height = size;
            glp.setMargins(gap, gap, gap, gap);
            grid.addView(v, glp);
        }
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        flp.gravity = Gravity.CENTER;
        root.addView(grid, flp);

        menu = root;
        wm.addView(menu, params(WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT));
    }

    private void hideMenu() {
        if (menu != null) { wm.removeView(menu); menu = null; }
    }
}
