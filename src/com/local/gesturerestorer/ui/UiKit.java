package com.local.gesturerestorer.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class UiKit {
    public static final int APP_ACCENT = Color.parseColor("#E4E4E7");

    private UiKit() {}

    public static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    public static Drawable makeSurfaceDrawable(Context ctx, String fillHex, String strokeHex, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(fillHex));
        gd.setCornerRadius(dp(ctx, radiusDp));
        gd.setStroke(dp(ctx, 1), Color.parseColor(strokeHex));
        return gd;
    }

    public static RippleDrawable makeRipple(Context ctx, Drawable content, String rippleHex, int radiusDp) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(Color.WHITE);
        mask.setCornerRadius(dp(ctx, radiusDp));
        return new RippleDrawable(ColorStateList.valueOf(Color.parseColor(rippleHex)), content, mask);
    }

    public static void attachTouchFeedback(final View v) {
        v.setClickable(true);
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                int act = event.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN) {
                    view.animate().scaleX(0.98f).scaleY(0.98f).setDuration(70).start();
                } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(110).start();
                }
                return false;
            }
        });
    }

    public static LinearLayout makeCardContainer(Context ctx) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 4));
        card.setBackground(makeSurfaceDrawable(ctx, "#101014", "#1CFFFFFF", 20));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 18);
        card.setLayoutParams(lp);
        return card;
    }

    public static void addSectionHeader(Context ctx, LinearLayout parent, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(10.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setLetterSpacing(0.10f);
        tv.setTextColor(Color.parseColor("#71717A"));
        tv.setPadding(dp(ctx, 6), dp(ctx, 2), dp(ctx, 6), dp(ctx, 8));
        parent.addView(tv);
    }

    public static void addDivider(Context ctx, LinearLayout parent) {
        View d = new View(ctx);
        d.setBackgroundColor(Color.parseColor("#12FFFFFF"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1);
        lp.leftMargin = dp(ctx, 14);
        lp.rightMargin = dp(ctx, 14);
        d.setLayoutParams(lp);
        parent.addView(d);
    }

    public static void setDot(Context ctx, View dot, boolean ok) {
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(dp(ctx, 4));
        gd.setColor(Color.parseColor(ok ? "#22C55E" : "#EF4444"));
        dot.setBackground(gd);
    }
}
