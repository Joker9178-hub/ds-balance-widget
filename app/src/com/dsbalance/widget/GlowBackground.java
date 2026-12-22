package com.dsbalance.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;

final class GlowBackground extends View {
    private final Ui.Palette palette;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    GlowBackground(Context context, Ui.Palette palette) {
        super(context);
        this.palette = palette;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        paint.setShader(new LinearGradient(0, 0, 0, height,
                palette.bgTop, palette.bgBottom, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, paint);

        drawOrb(canvas, width * 0.18f, height * 0.10f, width * 0.62f,
                palette.orb1);
        drawOrb(canvas, width * 0.92f, height * 0.30f, width * 0.56f,
                palette.orb2);
        drawOrb(canvas, width * 0.48f, height * 0.86f, width * 0.72f,
                palette.orb3);
        drawOrb(canvas, width * 0.78f, height * 0.16f, width * 0.34f,
                palette.orb3);
        drawOrb(canvas, width * 0.30f, height * 0.60f, width * 0.40f,
                palette.orb2);
        drawOrb(canvas, width * 0.82f, height * 0.80f, width * 0.34f,
                palette.orb1);
    }

    private void drawOrb(Canvas canvas, float cx, float cy, float radius, int color) {
        paint.setShader(new RadialGradient(cx, cy, radius, color,
                Ui.withAlpha(color, 0), Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, radius, paint);
    }
}
