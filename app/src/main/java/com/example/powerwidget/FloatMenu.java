package com.example.powerwidget;

import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;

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
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(0xAA333333);
        btn.setBackground(bg);
        btn.setAlpha(0.8f);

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

    private void showMenu() {
        String[] labels = svc.getResources().getStringArray(R.array.actions);
        FrameLayout root = new FrameLayout(svc);
        root.setBackgroundColor(0x66000000);
        root.setOnClickListener(v -> hideMenu());

        GridLayout grid = new GridLayout(svc);
        grid.setColumnCount(3);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xEE222222);
        bg.setCornerRadius(dp(16));
        grid.setBackground(bg);
        grid.setPadding(dp(8), dp(8), dp(8), dp(8));

        for (int a : MENU_ITEMS) {
            Button b = new Button(svc);
            b.setText(labels[a]);
            b.setTextColor(Color.WHITE);
            b.setTextSize(12);
            b.setAllCaps(false);
            b.setBackgroundColor(Color.TRANSPARENT);
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams();
            glp.width = dp(90); glp.height = dp(64);
            b.setLayoutParams(glp);
            b.setOnClickListener(v -> {
                hideMenu();
                // chờ menu biến mất rồi mới thực hiện (tránh chụp luôn menu)
                v.postDelayed(() -> svc.act(a), 150);
            });
            grid.addView(b);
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
