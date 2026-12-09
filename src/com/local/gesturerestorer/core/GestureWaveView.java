package com.local.gesturerestorer.core;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

public class GestureWaveView extends View {
    public enum Edge {
        LEFT, RIGHT, BOTTOM
    }

    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint haloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint specPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath = new Path();
    private final Path iconPath = new Path();
    private final RectF pillRect = new RectF();

    private Edge edge = Edge.LEFT;
    private float anchor = 0f;
    private float progress = 0f;
    private float maxReachPx;
    private float halfSpanPx;
    private boolean armed = false;
    private boolean holdActive = false;
    private GlideTheme curTheme = GlideTheme.STEALTH;
    private GlideTheme holdTheme = GlideTheme.EMERALD;
    private int animStyle = GesturePrefs.ANIM_FLUID;
    private GestureAction action = GestureAction.BACK;
    private ValueAnimator releaseAnim;

    public GestureWaveView(Context ctx) {
        super(ctx);
        float d = getResources().getDisplayMetrics().density;
        maxReachPx = 46f * d;
        halfSpanPx = 78f * d;

        bodyPaint.setStyle(Paint.Style.FILL);
        haloPaint.setStyle(Paint.Style.STROKE);
        haloPaint.setStrokeWidth(7.0f * d);
        haloPaint.setStrokeCap(Paint.Cap.ROUND);
        haloPaint.setStrokeJoin(Paint.Join.ROUND);

        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(1.6f * d);
        specPaint.setStyle(Paint.Style.STROKE);
        specPaint.setStrokeWidth(2.2f * d);
        specPaint.setStrokeCap(Paint.Cap.ROUND);

        iconPaint.setStyle(Paint.Style.STROKE);
        iconPaint.setStrokeWidth(2.4f * d);
        iconPaint.setStrokeCap(Paint.Cap.ROUND);
        iconPaint.setStrokeJoin(Paint.Join.ROUND);

        setVisibility(GONE);
    }

    public void applyTheme(GlideTheme theme, GlideTheme holdTheme, int style) {
        this.curTheme = theme != null ? theme : GlideTheme.STEALTH;
        this.holdTheme = holdTheme != null ? holdTheme : this.curTheme;
        this.animStyle = style;
    }

    public void updateDrag(Edge edge, float anchorPos, float rawProgress, boolean armed, boolean holdActive, GestureAction action) {
        if (releaseAnim != null) {
            releaseAnim.cancel();
            releaseAnim = null;
        }
        this.edge = edge;
        this.anchor = anchorPos;
        this.progress = Math.max(0f, Math.min(1.28f, rawProgress));
        this.armed = armed;
        this.holdActive = holdActive;
        this.action = action;
        if (getVisibility() != VISIBLE) {
            setVisibility(VISIBLE);
        }
        invalidate();
    }

    public void springBack() {
        if (getVisibility() != VISIBLE) return;
        if (releaseAnim != null) {
            releaseAnim.cancel();
        }
        final float start = progress;
        if (start <= 0.01f) {
            setVisibility(GONE);
            return;
        }
        releaseAnim = ValueAnimator.ofFloat(start, 0f);
        releaseAnim.setDuration(155);
        releaseAnim.setInterpolator(new DecelerateInterpolator(2.2f));
        releaseAnim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                progress = (Float) animation.getAnimatedValue();
                invalidate();
            }
        });
        releaseAnim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                setVisibility(GONE);
            }
        });
        releaseAnim.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (progress <= 0.01f) return;

        int w = getWidth();
        int h = getHeight();
        float d = getResources().getDisplayMetrics().density;

        float eased = (float) Math.pow(Math.min(1.25f, progress), 0.84);
        float reach = maxReachPx * eased * (holdActive ? 1.14f : 1.0f);
        float span = halfSpanPx * (0.86f + 0.14f * Math.min(progress, 1f));
        float alphaScale = Math.min(1f, progress * 1.15f);

        GlideTheme activeTheme = holdActive ? holdTheme : curTheme;
        int tint = activeTheme.accent;
        int glowClr = activeTheme.glow;
        int bStart = activeTheme.bodyStart;
        int bEnd = activeTheme.bodyEnd;

        int bodyA = Math.round((armed ? 225 : 165) * alphaScale);
        int cStart = Color.argb(bodyA, Color.red(bStart), Color.green(bStart), Color.blue(bStart));
        int cEnd = Color.argb(bodyA, Color.red(bEnd), Color.green(bEnd), Color.blue(bEnd));
        int haloA = Math.round((armed ? 95 : 42) * alphaScale);
        int rimA = Math.round((armed ? 235 : 130) * alphaScale);

        haloPaint.setColor(Color.argb(haloA, Color.red(glowClr), Color.green(glowClr), Color.blue(glowClr)));
        rimPaint.setColor(Color.argb(rimA, Color.red(tint), Color.green(tint), Color.blue(tint)));
        iconPaint.setColor(Color.argb(Math.round(255 * alphaScale),
                armed ? 255 : 220,
                armed ? 255 : 220,
                armed ? 255 : 225));

        float iconCx;
        float iconCy;

        if (animStyle == GesturePrefs.ANIM_PILL) {
            float pillThick = 34f * d;
            float pillLen = 58f * d;
            float offset = 10f * d + reach * 0.48f;

            if (edge == Edge.LEFT) {
                float cy = clamp(anchor, pillLen, h - pillLen);
                pillRect.set(offset - pillThick * 0.5f, cy - pillLen * 0.5f, offset + pillThick * 0.5f, cy + pillLen * 0.5f);
                bodyPaint.setShader(new LinearGradient(pillRect.left, cy, pillRect.right, cy, cStart, cEnd, Shader.TileMode.CLAMP));
                iconCx = offset;
                iconCy = cy;
            } else if (edge == Edge.RIGHT) {
                float cy = clamp(anchor, pillLen, h - pillLen);
                pillRect.set(w - offset - pillThick * 0.5f, cy - pillLen * 0.5f, w - offset + pillThick * 0.5f, cy + pillLen * 0.5f);
                bodyPaint.setShader(new LinearGradient(pillRect.right, cy, pillRect.left, cy, cStart, cEnd, Shader.TileMode.CLAMP));
                iconCx = w - offset;
                iconCy = cy;
            } else {
                float cx = clamp(anchor, pillLen, w - pillLen);
                pillRect.set(cx - pillLen * 0.5f, h - offset - pillThick * 0.5f, cx + pillLen * 0.5f, h - offset + pillThick * 0.5f);
                bodyPaint.setShader(new LinearGradient(cx, pillRect.bottom, cx, pillRect.top, cStart, cEnd, Shader.TileMode.CLAMP));
                iconCx = cx;
                iconCy = h - offset;
            }
            float rad = pillThick * 0.5f;
            haloPaint.setStrokeWidth(6f * d);
            canvas.drawRoundRect(pillRect, rad, rad, haloPaint);
            canvas.drawRoundRect(pillRect, rad, rad, bodyPaint);
            canvas.drawRoundRect(pillRect, rad, rad, rimPaint);
        } else if (animStyle == GesturePrefs.ANIM_GLOW) {
            float inset = 5f * d;
            float seg = 48f * d * Math.min(1.1f, progress);
            haloPaint.setStrokeWidth((armed ? 10.5f : 7.0f) * d);
            rimPaint.setStrokeWidth((armed ? 4.4f : 3.0f) * d);
            specPaint.setStrokeWidth((armed ? 1.8f : 1.2f) * d);
            specPaint.setColor(Color.argb(Math.round((armed ? 235 : 140) * alphaScale), 255, 255, 255));

            if (edge == Edge.LEFT) {
                float cy = clamp(anchor, seg, h - seg);
                canvas.drawLine(inset, cy - seg, inset, cy + seg, haloPaint);
                canvas.drawLine(inset, cy - seg, inset, cy + seg, rimPaint);
                canvas.drawLine(inset, cy - seg * 0.85f, inset, cy + seg * 0.85f, specPaint);
                iconCx = 24f * d * eased + 10f * d;
                iconCy = cy;
            } else if (edge == Edge.RIGHT) {
                float cy = clamp(anchor, seg, h - seg);
                canvas.drawLine(w - inset, cy - seg, w - inset, cy + seg, haloPaint);
                canvas.drawLine(w - inset, cy - seg, w - inset, cy + seg, rimPaint);
                canvas.drawLine(w - inset, cy - seg * 0.85f, w - inset, cy + seg * 0.85f, specPaint);
                iconCx = w - (24f * d * eased + 10f * d);
                iconCy = cy;
            } else {
                float cx = clamp(anchor, seg, w - seg);
                float half = seg * 1.2f;
                canvas.drawLine(cx - half, h - inset, cx + half, h - inset, haloPaint);
                canvas.drawLine(cx - half, h - inset, cx + half, h - inset, rimPaint);
                canvas.drawLine(cx - half * 0.85f, h - inset, cx + half * 0.85f, h - inset, specPaint);
                iconCx = cx;
                iconCy = h - (24f * d * eased + 10f * d);
            }
            rimPaint.setStrokeWidth(1.6f * d);
        } else {
            haloPaint.setStrokeWidth(7.0f * d);
            specPaint.setStrokeWidth(2.0f * d);
            specPaint.setColor(Color.argb(Math.round((armed ? 95 : 45) * alphaScale), 255, 255, 255));

            wavePath.reset();
            if (edge == Edge.LEFT) {
                float cy = clamp(anchor, span, h - span);
                wavePath.moveTo(0f, cy - span);
                wavePath.cubicTo(0f, cy - span * 0.48f, reach, cy - span * 0.36f, reach, cy);
                wavePath.cubicTo(reach, cy + span * 0.36f, 0f, cy + span * 0.48f, 0f, cy + span);
                wavePath.close();
                bodyPaint.setShader(new LinearGradient(0f, cy, reach, cy, cStart, cEnd, Shader.TileMode.CLAMP));
                iconCx = reach * 0.45f;
                iconCy = cy;
            } else if (edge == Edge.RIGHT) {
                float cy = clamp(anchor, span, h - span);
                wavePath.moveTo(w, cy - span);
                wavePath.cubicTo(w, cy - span * 0.48f, w - reach, cy - span * 0.36f, w - reach, cy);
                wavePath.cubicTo(w - reach, cy + span * 0.36f, w, cy + span * 0.48f, w, cy + span);
                wavePath.close();
                bodyPaint.setShader(new LinearGradient(w, cy, w - reach, cy, cStart, cEnd, Shader.TileMode.CLAMP));
                iconCx = w - reach * 0.45f;
                iconCy = cy;
            } else {
                float cx = clamp(anchor, span, w - span);
                float bSpan = span * 1.15f;
                wavePath.moveTo(cx - bSpan, h);
                wavePath.cubicTo(cx - bSpan * 0.48f, h, cx - bSpan * 0.35f, h - reach, cx, h - reach);
                wavePath.cubicTo(cx + bSpan * 0.35f, h - reach, cx + bSpan * 0.48f, h, cx + bSpan, h);
                wavePath.close();
                bodyPaint.setShader(new LinearGradient(cx, h, cx, h - reach, cStart, cEnd, Shader.TileMode.CLAMP));
                iconCx = cx;
                iconCy = h - reach * 0.45f;
            }
            canvas.drawPath(wavePath, haloPaint);
            canvas.drawPath(wavePath, bodyPaint);
            canvas.drawPath(wavePath, specPaint);
            canvas.drawPath(wavePath, rimPaint);
        }

        if (progress > 0.25f && action != GestureAction.NONE) {
            float s = (7.0f + (armed ? 1.4f : 0f)) * d * Math.min(1f, progress);
            drawActionGlyph(canvas, iconCx, iconCy, s);
        }
    }

    private void drawActionGlyph(Canvas canvas, float cx, float cy, float s) {
        iconPath.reset();
        switch (action) {
            case BACK:
                if (edge == Edge.RIGHT) {
                    iconPath.moveTo(cx + s * 0.32f, cy - s * 0.62f);
                    iconPath.lineTo(cx - s * 0.38f, cy);
                    iconPath.lineTo(cx + s * 0.32f, cy + s * 0.62f);
                } else if (edge == Edge.LEFT) {
                    iconPath.moveTo(cx - s * 0.32f, cy - s * 0.62f);
                    iconPath.lineTo(cx + s * 0.38f, cy);
                    iconPath.lineTo(cx - s * 0.32f, cy + s * 0.62f);
                } else {
                    iconPath.moveTo(cx + s * 0.32f, cy - s * 0.52f);
                    iconPath.lineTo(cx - s * 0.32f, cy);
                    iconPath.lineTo(cx + s * 0.32f, cy + s * 0.52f);
                }
                canvas.drawPath(iconPath, iconPaint);
                break;
            case HOME:
                canvas.drawCircle(cx, cy, s * 0.54f, iconPaint);
                break;
            case RECENTS:
                iconPath.addRoundRect(cx - s * 0.52f, cy - s * 0.52f, cx + s * 0.52f, cy + s * 0.52f,
                        s * 0.24f, s * 0.24f, Path.Direction.CW);
                canvas.drawPath(iconPath, iconPaint);
                break;
            case LAST_APP:
                iconPath.moveTo(cx - s * 0.55f, cy - s * 0.22f);
                iconPath.lineTo(cx + s * 0.55f, cy - s * 0.22f);
                iconPath.lineTo(cx + s * 0.22f, cy - s * 0.55f);
                iconPath.moveTo(cx + s * 0.55f, cy + s * 0.22f);
                iconPath.lineTo(cx - s * 0.55f, cy + s * 0.22f);
                iconPath.lineTo(cx - s * 0.22f, cy + s * 0.55f);
                canvas.drawPath(iconPath, iconPaint);
                break;
            case NOTIFICATIONS:
            case QUICK_SETTINGS:
                iconPath.moveTo(cx - s * 0.52f, cy - s * 0.22f);
                iconPath.lineTo(cx, cy + s * 0.35f);
                iconPath.lineTo(cx + s * 0.52f, cy - s * 0.22f);
                canvas.drawPath(iconPath, iconPaint);
                break;
            default:
                iconPath.moveTo(cx, cy - s * 0.52f);
                iconPath.lineTo(cx, cy + s * 0.52f);
                iconPath.moveTo(cx - s * 0.52f, cy);
                iconPath.lineTo(cx + s * 0.52f, cy);
                canvas.drawPath(iconPath, iconPaint);
                break;
        }
    }

    private static float clamp(float val, float min, float max) {
        if (min > max) return (min + max) * 0.5f;
        return Math.max(min, Math.min(max, val));
    }
}
