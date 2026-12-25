package com.dsbalance.widget;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.liquidglass.GlassMaterial;
import com.example.liquidglass.LiquidGlassView;

public class MainActivity extends Activity implements BalanceWidget.BalanceListener {
    private static final String DEEPSEEK = "deepseek";
    private static final String KIMI = "kimi";

    private static final int TAB_HOME = 0;
    private static final int TAB_DONATE = 1;
    private static final int TAB_SETTINGS = 2;

    private static final String PAGE_LIST = "list";
    private static final String PAGE_MODE = "mode";
    private static final String PAGE_STYLE = "style";

    private static final int LIGHT_NAVIGATION_FLAG = 0x00000010;

    private static final class NavItem {
        View view;
        ImageView icon;
        TextView label;
        int tab;
    }

    private SharedPreferences prefs;
    private Ui.Palette p;
    private FrameLayout pageHost;
    private GlowBackground glowBackground;
    private NavItem[] navItems;
    private int tab = TAB_HOME;
    private String settingsPage = PAGE_LIST;
    private String provider = DEEPSEEK;
    private String draftDeepseekKey = "";
    private String draftKimiKey = "";
    private String draftKey = "";
    private EditText keyInput;
    private TextView deepseekBalance;
    private TextView kimiBalance;
    private boolean autoPasteTried;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(BalanceWidget.PREFS, MODE_PRIVATE);
        provider = prefs.getString("provider", DEEPSEEK);
        draftDeepseekKey = prefs.getString("key", "");
        draftKimiKey = prefs.getString("kimi_key", "");
        draftKey = currentDraftKey();
        if (savedInstanceState != null) {
            tab = savedInstanceState.getInt("tab", TAB_HOME);
            settingsPage = savedInstanceState.getString("settingsPage", PAGE_LIST);
            provider = savedInstanceState.getString("provider", provider);
            draftDeepseekKey = savedInstanceState.getString("draftDeepseekKey",
                    draftDeepseekKey);
            draftKimiKey = savedInstanceState.getString("draftKimiKey", draftKimiKey);
            draftKey = savedInstanceState.getString("draftKey", draftKey);
        }
        buildRoot();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("tab", tab);
        outState.putString("settingsPage", settingsPage);
        outState.putString("provider", provider);
        outState.putString("draftDeepseekKey", draftDeepseekKey);
        outState.putString("draftKimiKey", draftKimiKey);
        outState.putString("draftKey", draftKey);
    }

    @Override
    protected void onResume() {
        super.onResume();
        BalanceWidget.setBalanceListener(this);
        refreshSummary();
    }

    @Override
    protected void onPause() {
        BalanceWidget.setBalanceListener(null);
        super.onPause();
    }

    @Override
    public void onBalancesUpdated() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                refreshSummary();
            }
        });
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) tryAutoPaste();
    }

    @Override
    public void onBackPressed() {
        if (tab == TAB_SETTINGS && !PAGE_LIST.equals(settingsPage)) {
            settingsPage = PAGE_LIST;
            showPage();
            return;
        }
        if (tab != TAB_HOME) {
            tab = TAB_HOME;
            showPage();
            return;
        }
        super.onBackPressed();
    }

    private int dp(float value) {
        return Ui.dp(this, value);
    }

    private void buildRoot() {
        p = Ui.palette(this);
        applyWindow();

        FrameLayout root = new FrameLayout(this);
        glowBackground = new GlowBackground(this, p);
        root.addView(glowBackground,
                new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(20), dp(4), dp(20), 0);
        root.addView(column, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        pageHost = new FrameLayout(this);
        column.addView(pageHost, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        FrameLayout navWrap = new FrameLayout(this);
        navWrap.setPadding(dp(4), dp(8), dp(4), dp(12));
        View nav = buildNav();
        navWrap.addView(nav, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(72)));
        column.addView(navWrap, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        setContentView(root);
        showPage();
    }

    private void applyWindow() {
        Window window = getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(p.bgTop);
        window.setNavigationBarColor(p.bgBottom);
        window.setBackgroundDrawable(new ColorDrawable(p.bgBottom));
        int flags = p.dark ? 0 : (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                | LIGHT_NAVIGATION_FLAG);
        window.getDecorView().setSystemUiVisibility(flags);
    }

    private View buildNav() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.HORIZONTAL);
        content.setGravity(Gravity.CENTER_VERTICAL);
        content.setPadding(dp(6), dp(4), dp(6), dp(4));

        NavItem home = addNavItem(content, TAB_HOME, R.drawable.ic_home,
                "主界面", 1f, false);
        NavItem donate = addNavItem(content, TAB_DONATE, R.drawable.ic_pencil,
                "打赏", 0.62f, true);
        NavItem settings = addNavItem(content, TAB_SETTINGS, R.drawable.ic_settings,
                "设置", 1f, false);
        navItems = new NavItem[]{home, donate, settings};

        LiquidGlassView bar = createGlass(34);
        bar.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        return bar;
    }

    private LiquidGlassView createGlass(int radiusDp) {
        LiquidGlassView glass = new LiquidGlassView(this);
        glass.setBackdropSource(glowBackground);
        glass.setCornerRadius(dp(radiusDp));
        glass.setMaterial(GlassMaterial.REGULAR);
        boolean soft = Ui.STYLE_HYPER.equals(p.style);
        glass.setRefractionHeight(dp(soft ? 4 : 12));
        glass.setBevelWidth(dp(soft ? 8 : 24));
        glass.setBlurAmount(soft ? 0.08f : 0.14f);
        glass.setSaturation(soft ? 125f : 150f);
        glass.setEnableChromaticDispersion(!soft);
        glass.setEdgeHighlightOpacity(soft ? 70f : 100f);
        if (p.dark) {
            glass.setGlassTint(p.bgTop, soft ? 0.42f : 0.38f);
        } else {
            glass.setGlassTint(0xFFFFFFFF, soft ? 0.45f : 0.58f);
        }
        return glass;
    }

    private LiquidGlassView glassPanel(View content, int radiusDp) {
        return glassPanel(content, radiusDp, null);
    }

    private LiquidGlassView glassPanel(View content, int radiusDp,
                                       View.OnClickListener click) {
        LiquidGlassView glass = createGlass(radiusDp);
        glass.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));
        if (click != null) {
            glass.setClickable(true);
            glass.setFocusable(true);
            glass.setOnClickListener(click);
            glass.setForeground(Ui.ripple(this,
                    new ColorDrawable(Color.TRANSPARENT), p.ripple, radiusDp));
        }
        return glass;
    }

    private NavItem addNavItem(LinearLayout bar, final int itemTab, int iconRes,
                               String labelText, float weight, boolean small) {
        final NavItem item = new NavItem();
        item.tab = itemTab;
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER);
        v.setClickable(true);
        v.setFocusable(true);
        v.setPadding(dp(8), dp(4), dp(8), dp(4));

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int size = small ? 18 : 22;
        icon.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        item.icon = icon;

        TextView label = Ui.text(this, labelText, small ? 9 : 11, p.muted, 1);
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, dp(small ? 2 : 3), 0, 0);
        item.label = label;

        v.addView(icon);
        v.addView(label);
        v.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectTab(item.tab);
            }
        });
        item.view = v;
        bar.addView(v, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, weight));
        return item;
    }

    private void updateNav() {
        for (NavItem item : navItems) {
            boolean active = item.tab == tab;
            GradientDrawable fill = Ui.rounded(this,
                    active ? p.selectFill : Color.TRANSPARENT, 24,
                    active ? p.selectStroke : 0, active ? 1 : 0);
            item.view.setBackground(Ui.ripple(this, fill, p.ripple, 24));
            item.icon.setColorFilter(active ? p.accent : p.muted);
            item.label.setTextColor(active ? p.accent : p.muted);
        }
    }

    private void selectTab(int newTab) {
        if (newTab == TAB_SETTINGS) {
            if (tab == newTab && PAGE_LIST.equals(settingsPage)) return;
            settingsPage = PAGE_LIST;
        } else if (tab == newTab) {
            return;
        }
        hideKeyboard();
        tab = newTab;
        showPage();
    }

    private void showPage() {
        keyInput = null;
        deepseekBalance = null;
        kimiBalance = null;
        pageHost.removeAllViews();
        View page;
        if (tab == TAB_HOME) {
            page = buildHome();
        } else if (tab == TAB_DONATE) {
            page = buildDonate();
        } else {
            page = buildSettings();
        }
        pageHost.addView(page, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        updateNav();
    }

    private ScrollView baseScroll() {
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        return scroll;
    }

    private LinearLayout pageColumn() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setPadding(dp(2), dp(14), dp(2), dp(28));
        return column;
    }

    private void addHeader(LinearLayout column, String title, String subtitle) {
        TextView titleView = Ui.text(this, title, 30, p.text, 2);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        titleLp.topMargin = dp(4);
        column.addView(titleView, titleLp);

        TextView subtitleView = Ui.text(this, subtitle, 13, p.muted, 0);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleLp.topMargin = dp(4);
        column.addView(subtitleView, subtitleLp);
    }

    private ImageView iconButton(int iconRes, int tint, String description,
                                 View.OnClickListener click) {
        ImageView image = new ImageView(this);
        image.setImageResource(iconRes);
        image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        image.setPadding(dp(8), dp(8), dp(8), dp(8));
        image.setColorFilter(tint);
        image.setBackground(Ui.rippleCircle(this,
                Ui.circle(this, p.iconBg, p.iconStroke, 1), p.ripple));
        image.setContentDescription(description);
        image.setClickable(true);
        image.setFocusable(true);
        image.setOnClickListener(click);
        return image;
    }

    private void addSubHeader(LinearLayout column, String title) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView back = iconButton(R.drawable.ic_back, p.text, "返回",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        settingsPage = PAGE_LIST;
                        showPage();
                    }
                });
        back.setLayoutParams(new LinearLayout.LayoutParams(dp(40), dp(40)));
        row.addView(back);

        TextView titleView = Ui.text(this, title, 24, p.text, 1);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        titleLp.leftMargin = dp(12);
        row.addView(titleView, titleLp);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(4);
        column.addView(row, rowLp);
    }

    private void addDescription(LinearLayout column, String text) {
        TextView view = Ui.text(this, text, 12, p.muted, 0);
        view.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        column.addView(view, lp);
    }

    private View buildHome() {
        ScrollView scroll = baseScroll();
        LinearLayout column = pageColumn();
        scroll.addView(column, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));

        addHeader(column, "API 余额", "DeepSeek / Kimi 余额桌面小组件");
        addBalanceSummary(column);
        addProviderSelector(column);

        TextView label = Ui.text(this, providerName() + " API Key", 12, p.muted, 1);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        labelLp.topMargin = dp(18);
        labelLp.bottomMargin = dp(8);
        column.addView(label, labelLp);

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        inputRow.setPadding(dp(16), dp(4), dp(8), dp(4));

        keyInput = new EditText(this);
        keyInput.setBackground(null);
        keyInput.setSingleLine(true);
        keyInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyInput.setHint("sk-...");
        keyInput.setHintTextColor(p.hint);
        keyInput.setTextColor(p.text);
        keyInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        keyInput.setText(draftKey);
        keyInput.setSelection(draftKey.length());
        keyInput.setPadding(0, dp(10), 0, dp(10));
        keyInput.setHighlightColor(Ui.withAlpha(p.accent, 0x55));
        keyInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                setDraftKey(s.toString());
            }
        });
        inputRow.addView(keyInput, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView paste = iconButton(R.drawable.ic_clipboard, p.accent,
                "从剪贴板粘贴", new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        pasteClipboard();
                    }
                });
        LinearLayout.LayoutParams pasteLp = new LinearLayout.LayoutParams(
                dp(36), dp(36));
        pasteLp.leftMargin = dp(4);
        inputRow.addView(paste, pasteLp);

        ImageView clear = iconButton(R.drawable.ic_close, p.danger,
                "清空 API Key", new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        clearKey();
                    }
                });
        LinearLayout.LayoutParams clearLp = new LinearLayout.LayoutParams(
                dp(36), dp(36));
        clearLp.leftMargin = dp(6);
        inputRow.addView(clear, clearLp);

        LinearLayout.LayoutParams inputLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        column.addView(glassPanel(inputRow, 22), inputLp);

        TextView save = Ui.text(this, "保存并刷新", 16, p.onPrimary, 1);
        save.setGravity(Gravity.CENTER);
        save.setClickable(true);
        save.setFocusable(true);
        save.setBackground(Ui.ripple(this, Ui.glass(this, p, 22, p.primary,
                p.primary2, p.cardStroke, p.highlight), p.ripple, 22));
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                saveKey();
            }
        });
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54));
        saveLp.topMargin = dp(16);
        column.addView(save, saveLp);

        TextView note = Ui.text(this,
                "在上方切换平台，分别保存两个 Key；主页和组件同时显示余额。\n"
                        + "保存后，长按桌面空白 → 添加小部件 → API 余额，拖出 2×2。\n"
                        + "小组件亮屏约 3 分钟刷新一次，点右上角 ↻ 手动刷新。\n"
                        + "Key 只保存在本机，只用于查询对应平台余额。",
                11, p.muted, 0);
        note.setLineSpacing(dp(3), 1f);
        note.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams noteLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        noteLp.topMargin = dp(18);
        column.addView(glassPanel(note, 22), noteLp);

        scroll.postDelayed(new Runnable() {
            @Override
            public void run() {
                tryAutoPaste();
            }
        }, 250);
        return scroll;
    }

    private String currentDraftKey() {
        return KIMI.equals(provider) ? draftKimiKey : draftDeepseekKey;
    }

    private void setDraftKey(String value) {
        draftKey = value;
        if (KIMI.equals(provider)) draftKimiKey = value;
        else draftDeepseekKey = value;
    }

    private String providerName() {
        return KIMI.equals(provider) ? "Kimi" : "DeepSeek";
    }

    private void selectProvider(String value) {
        if (value.equals(provider)) return;
        setDraftKey(draftKey);
        provider = value;
        draftKey = currentDraftKey();
        prefs.edit().putString("provider", provider).apply();
        hideKeyboard();
        showPage();
    }

    private void addBalanceSummary(LinearLayout column) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(12), dp(16), dp(12));

        LinearLayout ds = new LinearLayout(this);
        ds.setOrientation(LinearLayout.VERTICAL);
        ds.setGravity(Gravity.CENTER);
        ds.addView(Ui.text(this, "DeepSeek", 11, p.muted, 1));
        deepseekBalance = Ui.text(this, "--", 20, p.text, 1);
        deepseekBalance.setSingleLine(true);
        deepseekBalance.setPadding(0, dp(5), 0, 0);
        ds.addView(deepseekBalance);
        row.addView(ds, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout kimi = new LinearLayout(this);
        kimi.setOrientation(LinearLayout.VERTICAL);
        kimi.setGravity(Gravity.CENTER);
        kimi.addView(Ui.text(this, "Kimi", 11, p.muted, 1));
        kimiBalance = Ui.text(this, "--", 20, p.text, 1);
        kimiBalance.setSingleLine(true);
        kimiBalance.setPadding(0, dp(5), 0, 0);
        kimi.addView(kimiBalance);
        row.addView(kimi, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(18);
        column.addView(glassPanel(row, 22), lp);
        refreshSummary();
    }

    private void addProviderSelector(LinearLayout column) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(4), dp(4), dp(4));
        row.addView(providerChip("DeepSeek", DEEPSEEK), new LinearLayout.LayoutParams(
                0, dp(38), 1f));
        row.addView(providerChip("Kimi", KIMI), new LinearLayout.LayoutParams(
                0, dp(38), 1f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        column.addView(glassPanel(row, 22), lp);
    }

    private TextView providerChip(String text, final String value) {
        boolean selected = value.equals(provider);
        TextView chip = Ui.text(this, text, 13, selected ? p.accent : p.muted, 1);
        chip.setGravity(Gravity.CENTER);
        chip.setClickable(true);
        chip.setFocusable(true);
        GradientDrawable fill = Ui.rounded(this,
                selected ? p.selectFill : Color.TRANSPARENT, 18,
                selected ? p.selectStroke : 0, selected ? 1 : 0);
        chip.setBackground(Ui.ripple(this, fill, p.ripple, 18));
        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectProvider(value);
            }
        });
        return chip;
    }

    private void refreshSummary() {
        if (prefs == null) return;
        updateSummaryText(deepseekBalance, false);
        updateSummaryText(kimiBalance, true);
    }

    private void updateSummaryText(TextView view, boolean kimi) {
        if (view == null) return;
        String key = prefs.getString(kimi ? "kimi_key" : "key", "");
        String error = prefs.getString(kimi ? "kimi_error" : "error", "");
        long updated = prefs.getLong(kimi ? "kimi_updatedAt" : "updatedAt", 0);
        if (key.isEmpty()) {
            view.setText("未设置");
            view.setTextColor(p.muted);
        } else if (updated != 0) {
            String total = prefs.getString(kimi ? "kimi_total" : "total", "--");
            String currency = kimi ? "CNY" : prefs.getString("currency", "CNY");
            view.setText(symbol(currency) + total);
            view.setTextColor(error.isEmpty() ? p.text : p.danger);
        } else {
            view.setText(error.isEmpty() ? "待刷新" : error);
            view.setTextColor(error.isEmpty() ? p.muted : p.danger);
        }
    }

    private String symbol(String currency) {
        if ("CNY".equals(currency)) return "¥";
        if ("USD".equals(currency)) return "$";
        return currency + " ";
    }

    private View buildDonate() {
        ScrollView scroll = baseScroll();
        LinearLayout column = pageColumn();
        scroll.addView(column, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        addHeader(column, "支持作者", "打赏完全自愿，不影响任何功能");
        addDescription(column,
                "同一部手机可截图后，在微信/支付宝扫一扫里从相册识别。");
        addQrCard(column, R.drawable.donate_wechat, "微信支付");
        addQrCard(column, R.drawable.donate_alipay, "支付宝");

        TextView thanks = Ui.text(this, "感谢你的支持 ❤️", 12, p.muted, 0);
        thanks.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams thanksLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        thanksLp.topMargin = dp(22);
        column.addView(thanks, thanksLp);
        return scroll;
    }

    private void addQrCard(LinearLayout column, int imageRes, String labelText) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        TextView label = Ui.text(this, labelText, 15, p.text, 1);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        labelLp.bottomMargin = dp(8);
        card.addView(label, labelLp);
        ImageView image = new ImageView(this);
        image.setImageResource(imageRes);
        image.setAdjustViewBounds(true);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        card.addView(image, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        column.addView(glassPanel(card, p.radius), lp);
    }

    private View buildSettings() {
        if (PAGE_MODE.equals(settingsPage)) return buildModePage();
        if (PAGE_STYLE.equals(settingsPage)) return buildStylePage();
        return buildSettingsList();
    }

    private View buildSettingsList() {
        ScrollView scroll = baseScroll();
        LinearLayout column = pageColumn();
        scroll.addView(column, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        addHeader(column, "设置", "外观与偏好");

        addSectionLabel(column, "外观");
        addSettingsRow(column, "白天/黑夜模式", "选择 App 的外观模式",
                Ui.modeLabel(Ui.mode(this)), new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        settingsPage = PAGE_MODE;
                        showPage();
                    }
                });
        addSettingsRow(column, "玻璃风格", "选择界面玻璃质感",
                Ui.styleShortLabel(Ui.style(this)), new View.OnClickListener() {
                    @Override
                    public void onClick(View view) {
                        settingsPage = PAGE_STYLE;
                        showPage();
                    }
                });

        TextView footer = Ui.text(this, "API 余额 v1.6\nAPI Key 只保存在本机",
                11, p.hint, 0);
        footer.setGravity(Gravity.CENTER);
        footer.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams footerLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        footerLp.topMargin = dp(32);
        column.addView(footer, footerLp);
        return scroll;
    }

    private void addSectionLabel(LinearLayout column, String text) {
        TextView label = Ui.text(this, text, 11, p.hint, 1);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(26);
        lp.bottomMargin = dp(8);
        column.addView(label, lp);
    }

    private void addSettingsRow(LinearLayout column, String title, String subtitle,
                                String value, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(14), dp(14), dp(14));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = Ui.text(this, title, 15, p.text, 1);
        TextView subtitleView = Ui.text(this, subtitle, 11, p.muted, 0);
        subtitleView.setPadding(0, dp(2), 0, 0);
        texts.addView(titleView);
        texts.addView(subtitleView);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView valueView = Ui.text(this, value, 11, p.accent, 1);
        valueView.setSingleLine(true);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        valueLp.leftMargin = dp(8);
        row.addView(valueView, valueLp);

        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_chevron);
        chevron.setColorFilter(p.muted);
        chevron.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams chevronLp = new LinearLayout.LayoutParams(
                dp(18), dp(18));
        chevronLp.leftMargin = dp(4);
        row.addView(chevron, chevronLp);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        column.addView(glassPanel(row, p.radius, click), lp);
    }

    private View buildModePage() {
        ScrollView scroll = baseScroll();
        LinearLayout column = pageColumn();
        scroll.addView(column, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        addSubHeader(column, "白天/黑夜模式");
        addDescription(column, "选择 App 的外观，立即生效。");

        int mode = Ui.mode(this);
        addOption(column, "跟随系统", "随手机系统自动切换", mode == Ui.MODE_SYSTEM,
                new Runnable() {
                    @Override
                    public void run() {
                        Ui.setMode(MainActivity.this, Ui.MODE_SYSTEM);
                        BalanceWidget.requestRefresh(MainActivity.this);
                        rebuildRoot();
                    }
                });
        addOption(column, "白天", "始终使用浅色界面", mode == Ui.MODE_LIGHT,
                new Runnable() {
                    @Override
                    public void run() {
                        Ui.setMode(MainActivity.this, Ui.MODE_LIGHT);
                        BalanceWidget.requestRefresh(MainActivity.this);
                        rebuildRoot();
                    }
                });
        addOption(column, "黑夜", "始终使用深色界面", mode == Ui.MODE_DARK,
                new Runnable() {
                    @Override
                    public void run() {
                        Ui.setMode(MainActivity.this, Ui.MODE_DARK);
                        BalanceWidget.requestRefresh(MainActivity.this);
                        rebuildRoot();
                    }
                });
        return scroll;
    }

    private View buildStylePage() {
        ScrollView scroll = baseScroll();
        LinearLayout column = pageColumn();
        scroll.addView(column, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));
        addSubHeader(column, "玻璃风格");
        addDescription(column, "选择界面玻璃质感，立即生效。");

        String style = Ui.style(this);
        addOption(column, "液态玻璃", "使用 Liquid Glass 开源实现，真实折射与高光",
                Ui.STYLE_LIQUID.equals(style), new Runnable() {
                    @Override
                    public void run() {
                        Ui.setStyle(MainActivity.this, Ui.STYLE_LIQUID);
                        BalanceWidget.requestRefresh(MainActivity.this);
                        rebuildRoot();
                    }
                });
        addOption(column, "原生主题", "应用原生外观，柔和雾面",
                Ui.STYLE_HYPER.equals(style), new Runnable() {
                    @Override
                    public void run() {
                        Ui.setStyle(MainActivity.this, Ui.STYLE_HYPER);
                        BalanceWidget.requestRefresh(MainActivity.this);
                        rebuildRoot();
                    }
                });

        TextView credit = Ui.text(this,
                "液态玻璃：QWEA0/Liquid-Glass-Android（MIT）\n"
                        + "原生主题：应用默认外观",
                10, p.hint, 0);
        credit.setLineSpacing(dp(2), 1f);
        LinearLayout.LayoutParams creditLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        creditLp.topMargin = dp(18);
        column.addView(credit, creditLp);
        return scroll;
    }

    private void addOption(LinearLayout column, String title, String subtitle,
                           boolean checked, final Runnable click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(16), dp(16), dp(16));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView titleView = Ui.text(this, title, 15, p.text, 1);
        TextView subtitleView = Ui.text(this, subtitle, 11, p.muted, 0);
        subtitleView.setPadding(0, dp(2), 0, 0);
        texts.addView(titleView);
        texts.addView(subtitleView);
        row.addView(texts, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView radio = new ImageView(this);
        radio.setImageResource(checked ? R.drawable.ic_radio_on
                : R.drawable.ic_radio_off);
        radio.setColorFilter(checked ? p.accent : p.hint);
        radio.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams radioLp = new LinearLayout.LayoutParams(
                dp(22), dp(22));
        radioLp.leftMargin = dp(10);
        row.addView(radio, radioLp);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        column.addView(glassPanel(row, p.radius, new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                click.run();
            }
        }), lp);
    }

    private void rebuildRoot() {
        buildRoot();
    }

    private void saveKey() {
        if (keyInput == null) return;
        String newKey = keyInput.getText().toString().trim();
        if (newKey.isEmpty()) {
            Toast.makeText(this, "请输入 API Key", Toast.LENGTH_SHORT).show();
            return;
        }
        boolean kimi = KIMI.equals(provider);
        String oldKey = prefs.getString(kimi ? "kimi_key" : "key", "");
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(kimi ? "kimi_key" : "key", newKey);
        if (!newKey.equals(oldKey)) {
            clearBalance(editor, kimi);
        }
        editor.apply();
        setDraftKey(newKey);
        BalanceWidget.requestRefresh(this);
        hideKeyboard();
        Toast.makeText(this, "已保存 " + providerName() + "，正在刷新",
                Toast.LENGTH_SHORT).show();
    }

    private void clearKey() {
        boolean kimi = KIMI.equals(provider);
        SharedPreferences.Editor editor = prefs.edit();
        editor.remove(kimi ? "kimi_key" : "key");
        clearBalance(editor, kimi);
        editor.apply();
        setDraftKey("");
        if (keyInput != null) keyInput.setText("");
        BalanceWidget.requestRefresh(this);
        Toast.makeText(this, "已清空 " + providerName() + " API Key",
                Toast.LENGTH_SHORT).show();
    }

    private void clearBalance(SharedPreferences.Editor editor, boolean kimi) {
        if (kimi) {
            editor.remove("kimi_total").remove("kimi_voucher").remove("kimi_cash")
                    .remove("kimi_updatedAt").remove("kimi_error");
        } else {
            editor.remove("total").remove("currency").remove("granted")
                    .remove("toppedUp").remove("updatedAt").remove("error");
        }
    }

    private void pasteClipboard() {
        String clip = clipboardText();
        if (clip == null || clip.isEmpty()) {
            Toast.makeText(this, "剪贴板为空", Toast.LENGTH_SHORT).show();
            return;
        }
        if (keyInput != null) {
            keyInput.setText(clip);
            keyInput.setSelection(clip.length());
        }
        setDraftKey(clip);
        Toast.makeText(this, "已粘贴", Toast.LENGTH_SHORT).show();
    }

    private void tryAutoPaste() {
        if (autoPasteTried || tab != TAB_HOME || keyInput == null
                || keyInput.getText().length() > 0) return;
        String clip = clipboardText();
        if (clip == null) return;
        autoPasteTried = true;
        if (clip.startsWith("sk-")) {
            keyInput.setText(clip);
            keyInput.setSelection(clip.length());
            setDraftKey(clip);
            Toast.makeText(this, "已填入剪贴板内容", Toast.LENGTH_SHORT).show();
        }
    }

    private String clipboardText() {
        try {
            ClipboardManager manager = (ClipboardManager) getSystemService(
                    Context.CLIPBOARD_SERVICE);
            if (manager == null || !manager.hasPrimaryClip()) return null;
            ClipData clip = manager.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) return null;
            CharSequence text = clip.getItemAt(0).coerceToText(this);
            return text == null ? null : text.toString().trim();
        } catch (Exception e) {
            return null;
        }
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus == null) return;
        InputMethodManager imm = (InputMethodManager) getSystemService(
                Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
    }
}
