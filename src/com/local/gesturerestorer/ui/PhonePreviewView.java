package com.local.gesturerestorer.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import com.local.gesturerestorer.core.GestureAction;
import com.local.gesturerestorer.core.GesturePrefs;
import com.local.gesturerestorer.core.GestureWaveView;

public class PhonePreviewView extends View {
    public interface OnEdgeTapListener {
        void onEdgeTap(GestureWaveView.Edge edge);
    }

    private final Paint framePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txtPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF phoneRect = new RectF();
    private final RectF barRect = new RectF();
    private OnEdgeTapListener listener;

    public PhonePreviewView(Context ctx) {
        super(ctx);
        framePaint.setStyle(Paint.Style.STROKE);
        framePaint.setStrokeWidth(UiKit.dp(ctx, 2));
        framePaint.setColor(Color.parseColor("#2E2E35"));
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Color.parseColor("#070709"));
        edgePaint.setStyle(Paint.Style.FILL);
        edgePaint.setColor(UiKit.APP_ACCENT);
        txtPaint.setTextSize(UiKit.dp(ctx, 11));
        txtPaint.setTypeface(Typeface.DEFAULT_BOLD);
        txtPaint.setColor(Color.parseColor("#A1A1AA"));
        txtPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setOnEdgeTapListener(OnEdgeTapListener listener) {
        this.listener = listener;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Context ctx = getContext();
        float w = getWidth();
        float h = getHeight();
        float pw = Math.min(UiKit.dp(ctx, 112), w * 0.42f);
        float ph = h - UiKit.dp(ctx, 12);
        float left = (w - pw) * 0.5f;
        float top = UiKit.dp(ctx, 4);
        float right = left + pw;
        float bottom = top + ph;
        float rad = UiKit.dp(ctx, 20);

        phoneRect.set(left, top, right, bottom);
        canvas.drawRoundRect(phoneRect, rad, rad, fillPaint);
        canvas.drawRoundRect(phoneRect, rad, rad, framePaint);

        fillPaint.setColor(Color.parseColor("#18181D"));
        barRect.set(w * 0.5f - UiKit.dp(ctx, 12), top + UiKit.dp(ctx, 8),
                w * 0.5f + UiKit.dp(ctx, 12), top + UiKit.dp(ctx, 13));
        canvas.drawRoundRect(barRect, UiKit.dp(ctx, 3), UiKit.dp(ctx, 3), fillPaint);
        fillPaint.setColor(Color.parseColor("#070709"));

        float edgeT = UiKit.dp(ctx, 4);
        float edgeTop = top + ph * 0.36f;
        float edgeBot = bottom - UiKit.dp(ctx, 22);

        barRect.set(left + UiKit.dp(ctx, 3), edgeTop, left + UiKit.dp(ctx, 3) + edgeT, edgeBot);
        canvas.drawRoundRect(barRect, UiKit.dp(ctx, 2), UiKit.dp(ctx, 2), edgePaint);

        barRect.set(right - UiKit.dp(ctx, 3) - edgeT, edgeTop, right - UiKit.dp(ctx, 3), edgeBot);
        canvas.drawRoundRect(barRect, UiKit.dp(ctx, 2), UiKit.dp(ctx, 2), edgePaint);

        barRect.set(left + UiKit.dp(ctx, 20), bottom - UiKit.dp(ctx, 8),
                right - UiKit.dp(ctx, 20), bottom - UiKit.dp(ctx, 4));
        canvas.drawRoundRect(barRect, UiKit.dp(ctx, 2), UiKit.dp(ctx, 2), edgePaint);

        String lTxt = GesturePrefs.getAction(ctx, GesturePrefs.KEY_LEFT_QUICK, GestureAction.BACK).label;
        String rTxt = GesturePrefs.getAction(ctx, GesturePrefs.KEY_RIGHT_QUICK, GestureAction.BACK).label;
        String bTxt = GesturePrefs.isBottomSplit3(ctx)
                ? "3 Zones"
                : GesturePrefs.getAction(ctx, GesturePrefs.KEY_BOTTOM_QUICK, GestureAction.HOME).label;

        txtPaint.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(lTxt, left - UiKit.dp(ctx, 12), (edgeTop + edgeBot) * 0.5f + UiKit.dp(ctx, 4), txtPaint);
        txtPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(rTxt, right + UiKit.dp(ctx, 12), (edgeTop + edgeBot) * 0.5f + UiKit.dp(ctx, 4), txtPaint);
        txtPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(bTxt, w * 0.5f, bottom - UiKit.dp(ctx, 18), txtPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP && listener != null) {
            float x = e.getX();
            float y = e.getY();
            float w = getWidth();
            float h = getHeight();
            if (y > h * 0.72f) {
                listener.onEdgeTap(GestureWaveView.Edge.BOTTOM);
            } else if (x < w * 0.5f) {
                listener.onEdgeTap(GestureWaveView.Edge.LEFT);
            } else {
                listener.onEdgeTap(GestureWaveView.Edge.RIGHT);
            }
            return true;
        }
        return e.getActionMasked() == MotionEvent.ACTION_DOWN;
    }
}
