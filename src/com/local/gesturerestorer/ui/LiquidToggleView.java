package com.local.gesturerestorer.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;

public class LiquidToggleView extends View {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private float pos = 0f;
    private ValueAnimator anim;

    public LiquidToggleView(Context ctx) {
        super(ctx);
        setLayoutParams(new LinearLayout.LayoutParams(UiKit.dp(ctx, 48), UiKit.dp(ctx, 28)));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(UiKit.dp(ctx, 1));
    }

    public void setChecked(boolean checked, boolean animate) {
        float target = checked ? 1f : 0f;
        if (anim != null) anim.cancel();
        if (!animate) {
            pos = target;
            invalidate();
            return;
        }
        anim = ValueAnimator.ofFloat(pos, target);
        anim.setDuration(165);
        anim.setInterpolator(new DecelerateInterpolator(2f));
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                pos = (Float) animation.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float pad = UiKit.dp(getContext(), 3);
        float r = h * 0.5f;

        trackPaint.setColor(Color.rgb(blend(28, 34, pos), blend(28, 197, pos), blend(34, 94, pos)));
        rect.set(0f, 0f, w, h);
        canvas.drawRoundRect(rect, r, r, trackPaint);

        borderPaint.setColor(Color.argb(blend(75, 165, pos), blend(120, 134, pos), blend(120, 239, pos), blend(130, 172, pos)));
        rect.set(0.5f, 0.5f, w - 0.5f, h - 0.5f);
        canvas.drawRoundRect(rect, r, r, borderPaint);

        float thumbR = (h - pad * 2f) * 0.5f;
        float cx = pad + thumbR + (w - (pad + thumbR) * 2f) * pos;
        int sh = blend(165, 255, pos);
        thumbPaint.setColor(Color.rgb(sh, sh, blend(175, 255, pos)));
        canvas.drawCircle(cx, h * 0.5f, thumbR, thumbPaint);
    }

    private static int blend(int a, int b, float t) {
        return Math.round(a + (b - a) * t);
    }
}
