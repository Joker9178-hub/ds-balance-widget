package com.dsbalance.widget;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.HttpsURLConnection;

public class BalanceWidget extends AppWidgetProvider {
    public static final String PREFS = "ds_balance";
    public static final String ACTION_REFRESH = "com.dsbalance.widget.REFRESH";
    private static final String API = "https://api.deepseek.com/user/balance";
    private static final long INTERVAL = 3 * 60 * 1000L;
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (ACTION_REFRESH.equals(action)
                || AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            final PendingResult pending = goAsync();
            final Context app = context.getApplicationContext();
            EXECUTOR.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        refresh(app);
                    } catch (Throwable ignored) {
                    } finally {
                        try {
                            scheduleNext(app);
                        } catch (Throwable ignored) {
                        }
                        pending.finish();
                    }
                }
            });
        } else {
            super.onReceive(context, intent);
        }
    }

    public static void requestRefresh(Context context) {
        Intent i = new Intent(context, BalanceWidget.class).setAction(ACTION_REFRESH);
        context.sendBroadcast(i);
    }

    @Override
    public void onEnabled(Context context) {
        scheduleNext(context);
    }

    @Override
    public void onDisabled(Context context) {
        cancelNext(context);
    }

    private static PendingIntent alarmIntent(Context context) {
        Intent i = new Intent(context, BalanceWidget.class).setAction(ACTION_REFRESH);
        return PendingIntent.getBroadcast(context, 2, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void scheduleNext(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int count = manager.getAppWidgetIds(
                new ComponentName(context, BalanceWidget.class)).length;
        String key = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString("key", "");
        if (count == 0 || key.isEmpty()) {
            cancelNext(context);
            return;
        }
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm != null) {
            alarm.set(AlarmManager.ELAPSED_REALTIME,
                    SystemClock.elapsedRealtime() + INTERVAL, alarmIntent(context));
        }
    }

    private static void cancelNext(Context context) {
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm != null) alarm.cancel(alarmIntent(context));
    }

    private void refresh(Context context) {
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String key = p.getString("key", "");
        if (key.isEmpty()) {
            updateAll(context);
            return;
        }
        try {
            HttpsURLConnection c = (HttpsURLConnection) new URL(API).openConnection();
            c.setConnectTimeout(3500);
            c.setReadTimeout(3500);
            c.setRequestMethod("GET");
            c.setRequestProperty("Authorization", "Bearer " + key);
            c.setRequestProperty("Accept", "application/json");
            int code = c.getResponseCode();
            InputStream stream = code >= 200 && code < 300
                    ? c.getInputStream() : c.getErrorStream();
            String body = read(stream);
            c.disconnect();
            if (code != 200) {
                String error = code == 401 ? "Key 无效"
                        : code == 402 ? "余额不足"
                        : code == 429 ? "请求过频" : "错误 " + code;
                p.edit().putString("error", error).apply();
                updateAll(context);
                return;
            }
            JSONObject jo = new JSONObject(body);
            JSONArray infos = jo.optJSONArray("balance_infos");
            if (infos == null || infos.length() == 0) {
                p.edit().putString("error", "无余额数据").apply();
                updateAll(context);
                return;
            }
            JSONObject info = null;
            for (int i = 0; i < infos.length(); i++) {
                JSONObject x = infos.optJSONObject(i);
                if (x != null && "CNY".equals(x.optString("currency"))) {
                    info = x;
                    break;
                }
            }
            if (info == null) info = infos.optJSONObject(0);
            boolean available = jo.optBoolean("is_available", true);
            SharedPreferences.Editor ed = p.edit();
            ed.putString("total", info.optString("total_balance", "--"))
              .putString("currency", info.optString("currency", "CNY"))
              .putString("granted", info.optString("granted_balance", "0.00"))
              .putString("toppedUp", info.optString("topped_up_balance", "0.00"))
              .putLong("updatedAt", System.currentTimeMillis());
            if (available) ed.remove("error");
            else ed.putString("error", "账户不可用");
            ed.apply();
            updateAll(context);
        } catch (Exception e) {
            p.edit().putString("error", "刷新失败").apply();
            updateAll(context);
        }
    }

    private static String read(InputStream in) throws Exception {
        if (in == null) return "";
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }
        return sb.toString();
    }

    private static String symbol(String currency) {
        if ("CNY".equals(currency)) return "¥";
        if ("USD".equals(currency)) return "$";
        return currency + " ";
    }

    private void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName name = new ComponentName(context, BalanceWidget.class);
        int[] ids = manager.getAppWidgetIds(name);
        if (ids.length == 0) return;
        RemoteViews views = build(context);
        for (int id : ids) manager.updateAppWidget(id, views);
    }

    private RemoteViews build(Context context) {
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Ui.Palette c = Ui.palette(context);
        String key = p.getString("key", "");
        String total = p.getString("total", "--");
        String currency = p.getString("currency", "CNY");
        String granted = p.getString("granted", "0.00");
        String toppedUp = p.getString("toppedUp", "0.00");
        long updatedAt = p.getLong("updatedAt", 0);
        String error = p.getString("error", "");
        String sym = symbol(currency);

        RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget_balance);
        int bg = context.getResources().getIdentifier(
                "widget_bg_" + (Ui.STYLE_HYPER.equals(c.style) ? "hyper" : "liquid")
                        + "_" + (c.dark ? "dark" : "light"),
                "drawable", context.getPackageName());
        if (bg != 0) v.setInt(R.id.root, "setBackgroundResource", bg);
        int refreshBg = context.getResources().getIdentifier(
                c.dark ? "widget_refresh_dark" : "widget_refresh_light",
                "drawable", context.getPackageName());
        if (refreshBg != 0) v.setInt(R.id.refresh, "setBackgroundResource", refreshBg);
        v.setTextColor(R.id.label, c.muted);
        v.setTextColor(R.id.total, c.text);
        v.setTextColor(R.id.detail, c.muted);
        v.setTextColor(R.id.refresh, c.accent);
        v.setTextColor(R.id.status, c.muted);
        if (key.isEmpty()) {
            v.setTextViewText(R.id.total, "--");
            v.setTextViewText(R.id.detail, "点此填写 API Key");
            v.setTextViewText(R.id.status, "");
        } else if (updatedAt == 0) {
            v.setTextViewText(R.id.total, "--");
            v.setTextViewText(R.id.detail, error.isEmpty() ? "点 ↻ 刷新" : "点 ↻ 重试");
            v.setTextViewText(R.id.status, error);
            v.setTextColor(R.id.status, c.danger);
        } else {
            v.setTextViewText(R.id.total, sym + total);
            v.setTextViewText(R.id.detail,
                    "充值 " + sym + toppedUp + " · 赠送 " + sym + granted);
            String time = new SimpleDateFormat("HH:mm", Locale.getDefault())
                    .format(new Date(updatedAt));
            v.setTextViewText(R.id.status,
                    error.isEmpty() ? time + " 更新" : error + " · " + time);
            v.setTextColor(R.id.status,
                    error.isEmpty() ? c.muted : c.danger);
        }

        Intent open = new Intent(context, MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(
                context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        Intent refresh = new Intent(context, BalanceWidget.class).setAction(ACTION_REFRESH);
        v.setOnClickPendingIntent(R.id.refresh, PendingIntent.getBroadcast(
                context, 1, refresh,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        return v;
    }
}
