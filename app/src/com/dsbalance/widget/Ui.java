package com.dsbalance.widget;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.widget.TextView;

final class Ui {
    static final int MODE_SYSTEM = 0;
    static final int MODE_LIGHT = 1;
    static final int MODE_DARK = 2;

    static final String STYLE_LIQUID = "liquid";
    static final String STYLE_HYPER = "hyper";

    private static final String KEY_MODE = "theme_mode";
    private static final String KEY_STYLE = "theme_style";

    static final class Palette {
        boolean dark;
        String style;
        int bgTop, bgBottom, orb1, orb2, orb3;
        int text, muted, hint;
        int cardTop, cardBottom, cardStroke, highlight;
        int navTop, navBottom, navStroke;
        int accent, primary, primary2, onPrimary;
        int iconBg, iconStroke, danger, ripple;
        int selectFill, selectStroke;
        int radius;
    }

    static int dp(Context context, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(BalanceWidget.PREFS, Context.MODE_PRIVATE);
    }

    static boolean systemDark(Context context) {
        return (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    static int mode(Context context) {
        return prefs(context).getInt(KEY_MODE, MODE_LIGHT);
    }

    static String style(Context context) {
        return prefs(context).getString(KEY_STYLE, STYLE_LIQUID);
    }

    static void setMode(Context context, int mode) {
        prefs(context).edit().putInt(KEY_MODE, mode).apply();
    }

    static void setStyle(Context context, String style) {
        prefs(context).edit().putString(KEY_STYLE, style).apply();
    }

    static String modeLabel(int mode) {
        if (mode == MODE_SYSTEM) return "跟随系统";
        if (mode == MODE_LIGHT) return "白天";
        return "黑夜";
    }

    static String styleLabel(String style) {
        if (STYLE_HYPER.equals(style)) return "原生主题";
        return "液态玻璃";
    }

    static String styleShortLabel(String style) {
        if (STYLE_HYPER.equals(style)) return "原生主题";
        return "液态玻璃";
    }

    static Palette palette(Context context) {
        int mode = mode(context);
        boolean dark = mode == MODE_DARK
                || (mode == MODE_SYSTEM && systemDark(context));
        return palette(dark, style(context));
    }

    static Palette palette(boolean dark, String style) {
        Palette p = new Palette();
        p.dark = dark;
        p.style = style;
        boolean hyper = STYLE_HYPER.equals(style);
        p.radius = hyper ? 30 : 26;

        if (!hyper) {
            if (dark) {
                p.bgTop = 0xFF0A1022;
                p.bgBottom = 0xFF04070F;
                p.orb1 = 0x8C2E63FF;
                p.orb2 = 0x7000C2D6;
                p.orb3 = 0x668A4DFF;
                p.text = 0xFFF7FAFF;
                p.muted = 0xFFA9B6CB;
                p.hint = 0xFF6D7C96;
                p.cardTop = 0xB8172A47;
                p.cardBottom = 0x99101D33;
                p.cardStroke = 0x4DFFFFFF;
                p.highlight = 0x26FFFFFF;
                p.navTop = 0xC01B2D4B;
                p.navBottom = 0xA8122139;
                p.navStroke = 0x55FFFFFF;
                p.accent = 0xFF9DB7FF;
                p.primary = 0xFF5D7DFF;
                p.primary2 = 0xFF3D5AF0;
                p.onPrimary = 0xFFFFFFFF;
                p.iconBg = 0x2EFFFFFF;
                p.iconStroke = 0x66FFFFFF;
                p.danger = 0xFFFF9D9D;
                p.ripple = 0x40FFFFFF;
            } else {
                p.bgTop = 0xFFF6FBFF;
                p.bgBottom = 0xFFD8E8FF;
                p.orb1 = 0x9977B6FF;
                p.orb2 = 0x8081DFF5;
                p.orb3 = 0x66C8B4FF;
                p.text = 0xFF0C1424;
                p.muted = 0xFF52627A;
                p.hint = 0xFF8998AD;
                p.cardTop = 0xD9FFFFFF;
                p.cardBottom = 0xBFFFFFFF;
                p.cardStroke = 0xE6FFFFFF;
                p.highlight = 0x66FFFFFF;
                p.navTop = 0xE6FFFFFF;
                p.navBottom = 0xC7FFFFFF;
                p.navStroke = 0xFFFFFFFF;
                p.accent = 0xFF2563EB;
                p.primary = 0xFF2563EB;
                p.primary2 = 0xFF4E80FF;
                p.onPrimary = 0xFFFFFFFF;
                p.iconBg = 0x1F2563EB;
                p.iconStroke = 0x40FFFFFF;
                p.danger = 0xFFD14343;
                p.ripple = 0x1F2563EB;
            }
        } else {
            if (dark) {
                p.bgTop = 0xFF0D0F17;
                p.bgBottom = 0xFF14151E;
                p.orb1 = 0x66808BFF;
                p.orb2 = 0x59F0A879;
                p.orb3 = 0x5574D8D1;
                p.text = 0xFFF8FAFC;
                p.muted = 0xFFAAB1C1;
                p.hint = 0xFF7C8394;
                p.cardTop = 0xC2212230;
                p.cardBottom = 0xA8141520;
                p.cardStroke = 0x66FFFFFF;
                p.highlight = 0x30FFFFFF;
                p.navTop = 0xCC242532;
                p.navBottom = 0xAA161722;
                p.navStroke = 0x66FFFFFF;
                p.accent = 0xFFB0BAFF;
                p.primary = 0xFF6C7DFF;
                p.primary2 = 0xFF5567E6;
                p.onPrimary = 0xFFFFFFFF;
                p.iconBg = 0x30FFFFFF;
                p.iconStroke = 0x66FFFFFF;
                p.danger = 0xFFFFA0A0;
                p.ripple = 0x40FFFFFF;
            } else {
                p.bgTop = 0xFFFBF8F3;
                p.bgBottom = 0xFFEBF0F8;
                p.orb1 = 0x80FFD4A8;
                p.orb2 = 0x66C9D8FF;
                p.orb3 = 0x66C8F0E6;
                p.text = 0xFF171920;
                p.muted = 0xFF5E6676;
                p.hint = 0xFF8D94A4;
                p.cardTop = 0xE3FFFFFF;
                p.cardBottom = 0xC8FFFFFF;
                p.cardStroke = 0xF0FFFFFF;
                p.highlight = 0x66FFFFFF;
                p.navTop = 0xF0FFFFFF;
                p.navBottom = 0xD9FFFFFF;
                p.navStroke = 0xFFFFFFFF;
                p.accent = 0xFF4F63E8;
                p.primary = 0xFF4F63E8;
                p.primary2 = 0xFF6E81FF;
                p.onPrimary = 0xFFFFFFFF;
                p.iconBg = 0x1F4F63E8;
                p.iconStroke = 0x40FFFFFF;
                p.danger = 0xFFCC3D3D;
                p.ripple = 0x1F4F63E8;
            }
        }
        p.selectFill = withAlpha(p.accent, dark ? 0x3D : 0x33);
        p.selectStroke = withAlpha(p.accent, dark ? 0x66 : 0x55);
        return p;
    }

    static Drawable glass(Context context, Palette p, int radius) {
        return glass(context, p, radius, p.cardTop, p.cardBottom, p.cardStroke,
                p.highlight);
    }

    static Drawable glass(Context context, Palette p, int radius, int top, int bottom,
                          int stroke, int highlight) {
        GradientDrawable base = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        base.setShape(GradientDrawable.RECTANGLE);
        base.setCornerRadius(dp(context, radius));
        if (stroke != 0) base.setStroke(dp(context, 1), stroke);
        if (highlight == 0) return base;

        GradientDrawable shine = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{highlight, highlight & 0x00FFFFFF});
        shine.setShape(GradientDrawable.RECTANGLE);
        shine.setCornerRadius(dp(context, radius));
        LayerDrawable layer = new LayerDrawable(new Drawable[]{base, shine});
        int inset = dp(context, 1);
        layer.setLayerInset(1, inset, inset, inset, inset);
        return layer;
    }

    static GradientDrawable rounded(Context context, int color, int radius,
                                    int stroke, int strokeWidthDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(dp(context, radius));
        if (stroke != 0 && strokeWidthDp > 0) {
            d.setStroke(dp(context, strokeWidthDp), stroke);
        }
        return d;
    }

    static GradientDrawable circle(Context context, int color, int stroke,
                                   int strokeWidthDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(color);
        if (stroke != 0 && strokeWidthDp > 0) {
            d.setStroke(dp(context, strokeWidthDp), stroke);
        }
        return d;
    }

    static Drawable ripple(Context context, Drawable content, int rippleColor,
                           int radius) {
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.RECTANGLE);
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(dp(context, radius));
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    static Drawable rippleCircle(Context context, Drawable content, int rippleColor) {
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);
        mask.setColor(0xFFFFFFFF);
        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    static TextView text(Context context, String value, float sizeSp, int color,
                         int weight) {
        TextView tv = new TextView(context);
        tv.setText(value);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTextColor(color);
        tv.setIncludeFontPadding(false);
        if (weight == 2) {
            tv.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        } else if (weight == 1) {
            tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        } else {
            tv.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        }
        return tv;
    }
}
