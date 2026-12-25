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
import java.lang.ref.WeakReference;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.HttpsURLConnection;

public class BalanceWidget extends AppWidgetProvider {
    public interface BalanceListener {
        void onBalancesUpdated();
    }

    public static final String PREFS = "ds_balance";
    public static final String ACTION_REFRESH = "com.dsbalance.widget.REFRESH";
    private static final String DEEPSEEK_API = "https://api.deepseek.com/user/balance";
    private static final String KIMI_API = "https://api.moonshot.cn/v1/users/me/balance";
    private static final long INTERVAL = 3 * 60 * 1000L;
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final ExecutorService NETWORK = Executors.newFixedThreadPool(2);
    private static WeakReference<BalanceListener> listener = new WeakReference<>(null);

    public static void setBalanceListener(BalanceListener value) {
        listener = new WeakReference<>(value);
    }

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
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        boolean hasKey = !p.getString("key", "").isEmpty()
                || !p.getString("kimi_key", "").isEmpty();
        if (count == 0 || !hasKey) {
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
        final SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        final String deepseekKey = p.getString("key", "");
        final String kimiKey = p.getString("kimi_key", "");
        Future<?> deepseek = null;
        Future<?> kimi = null;
        if (!deepseekKey.isEmpty()) {
            deepseek = NETWORK.submit(new Runnable() {
                @Override
                public void run() {
                    refreshProvider(p, deepseekKey, false);
                }
            });
        }
        if (!kimiKey.isEmpty()) {
            kimi = NETWORK.submit(new Runnable() {
                @Override
                public void run() {
                    refreshProvider(p, kimiKey, true);
                }
            });
        }
        waitFor(deepseek);
        waitFor(kimi);
        updateAll(context);
    }

    private static void waitFor(Future<?> future) {
        if (future == null) return;
        try {
            future.get(9, TimeUnit.SECONDS);
        } catch (Exception e) {
            future.cancel(true);
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
        }
    }

    private void refreshProvider(SharedPreferences p, String key, boolean kimi) {
        String errorKey = kimi ? "kimi_error" : "error";
        try {
            String api = kimi ? KIMI_API : DEEPSEEK_API;
            HttpsURLConnection c = (HttpsURLConnection) new URL(api).openConnection();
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
                p.edit().putString(errorKey, errorText(code)).apply();
                return;
            }
            JSONObject jo = new JSONObject(body);
            if (kimi) saveKimi(p, jo);
            else saveDeepseek(p, jo);
        } catch (Exception e) {
            p.edit().putString(errorKey, "刷新失败").apply();
        }
    }

    private static String errorText(int code) {
        if (code == 401 || code == 403) return "Key 无效";
        if (code == 402) return "余额不足";
        if (code == 429) return "请求过频";
        return "错误 " + code;
    }

    private static void saveDeepseek(SharedPreferences p, JSONObject jo) {
        JSONArray infos = jo.optJSONArray("balance_infos");
        if (infos == null || infos.length() == 0) {
            p.edit().putString("error", "无余额数据").apply();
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
    }

    private static void saveKimi(SharedPreferences p, JSONObject jo) {
        JSONObject data = jo.optJSONObject("data");
        if (data == null || jo.optInt("code", 0) != 0
                || !jo.optBoolean("status", true)) {
            p.edit().putString("kimi_error", "无余额数据").apply();
            return;
        }
        p.edit()
                .putString("kimi_total", data.optString("available_balance", "--"))
                .putString("kimi_voucher", data.optString("voucher_balance", "0.00"))
                .putString("kimi_cash", data.optString("cash_balance", "0.00"))
                .putLong("kimi_updatedAt", System.currentTimeMillis())
                .remove("kimi_error")
                .apply();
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
        BalanceListener current = listener.get();
        if (current != null) current.onBalancesUpdated();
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
        String deepseekKey = p.getString("key", "");
        String kimiKey = p.getString("kimi_key", "");
        long deepseekUpdated = p.getLong("updatedAt", 0);
        long kimiUpdated = p.getLong("kimi_updatedAt", 0);
        long updatedAt = Math.max(deepseekUpdated, kimiUpdated);
        String deepseekError = p.getString("error", "");
        String kimiError = p.getString("kimi_error", "");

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
        v.setTextColor(R.id.detail, c.text);
        v.setTextColor(R.id.refresh, c.accent);
        v.setTextColor(R.id.status, c.muted);

        if (deepseekKey.isEmpty() && kimiKey.isEmpty()) {
            v.setTextViewText(R.id.total, "--");
            v.setTextViewText(R.id.detail, "点此填写 API Key");
            v.setTextViewText(R.id.status, "");
            v.setTextColor(R.id.detail, c.muted);
        } else {
            v.setTextViewText(R.id.total, widgetAmount(p, false));
            v.setTextViewText(R.id.detail, widgetAmount(p, true));
            String time = updatedAt == 0 ? "待刷新"
                    : new SimpleDateFormat("HH:mm", Locale.getDefault())
                    .format(new Date(updatedAt)) + " 更新";
            StringBuilder errors = new StringBuilder();
            if (!deepseekError.isEmpty()) errors.append("DS ").append(deepseekError);
            if (!kimiError.isEmpty()) {
                if (errors.length() > 0) errors.append(" · ");
                errors.append("Kimi ").append(kimiError);
            }
            v.setTextViewText(R.id.status,
                    errors.length() == 0 ? time : errors + " · " + time);
            v.setTextColor(R.id.status, errors.length() == 0 ? c.muted : c.danger);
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

    private static String widgetAmount(SharedPreferences p, boolean kimi) {
        String name = kimi ? "Kimi" : "DS";
        String key = p.getString(kimi ? "kimi_key" : "key", "");
        if (key.isEmpty()) return name + " 未设置";
        long updated = p.getLong(kimi ? "kimi_updatedAt" : "updatedAt", 0);
        if (updated == 0) {
            String error = p.getString(kimi ? "kimi_error" : "error", "");
            return name + (error.isEmpty() ? " 待刷新" : " " + error);
        }
        String total = p.getString(kimi ? "kimi_total" : "total", "--");
        String currency = kimi ? "CNY" : p.getString("currency", "CNY");
        return name + " " + symbol(currency) + total;
    }
}
