package com.example.powerwidget;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Ô trong bảng Cài đặt nhanh (kéo thanh thông báo xuống). */
public abstract class BaseTile extends TileService {
    abstract int action();

    @Override
    public void onStartListening() {
        Tile t = getQsTile();
        if (t == null) return;
        t.setState(PowerService.instance != null ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onClick() {
        if (PowerService.instance != null) {
            // chờ bảng cài đặt nhanh thu lại rồi mới thực hiện
            getMainExecutor().execute(() -> {
                try { Thread.sleep(120); } catch (InterruptedException ignored) {}
                PowerService.run(action());
            });
            return;
        }
        Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= 34)
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE));
        else
            startActivityAndCollapse(i);
    }
}
