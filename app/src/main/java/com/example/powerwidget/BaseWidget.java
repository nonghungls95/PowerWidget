package com.example.powerwidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.widget.RemoteViews;

public abstract class BaseWidget extends AppWidgetProvider {
    static final String ACTION_CLICK = "com.example.powerwidget.CLICK";

    abstract int layout();
    abstract int globalAction();

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        Intent i = new Intent(ctx, getClass()).setAction(ACTION_CLICK);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        RemoteViews rv = new RemoteViews(ctx.getPackageName(), layout());
        rv.setOnClickPendingIntent(R.id.btn, pi);
        for (int id : ids) mgr.updateAppWidget(id, rv);
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        super.onReceive(ctx, intent);
        if (ACTION_CLICK.equals(intent.getAction()) && !PowerService.run(globalAction())) {
            // Chưa bật dịch vụ trợ năng -> mở cài đặt
            ctx.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }
}
