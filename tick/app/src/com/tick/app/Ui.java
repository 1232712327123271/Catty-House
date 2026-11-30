package com.tick.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

class Ui {
    static final int BG = 0xFFF6F6F4;
    static final int CARD = 0xFFFFFFFF;
    static final int INK = 0xFF121214;
    static final int SUB = 0xFF8A8A90;
    static final int LINE = 0xFFE7E7E3;
    static final int LINE_STRONG = 0xFFD6D6D0;
    static final int SOFT = 0xFFEFEFEC;
    static final int GREEN = 0xFF12B76A;
    static final int GREEN_SOFT = 0xFFE9F8F0;
    static final int RED = 0xFFF0463B;
    static final int RED_SOFT = 0xFFFDECEA;

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static float fdp(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    static GradientDrawable round(int color, int radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    static GradientDrawable roundStroke(int color, int radiusPx, int strokeColor, int strokeWidth) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        g.setStroke(strokeWidth, strokeColor);
        return g;
    }

    static Drawable ripple(Context c, int color, int radiusPx) {
        GradientDrawable content = round(color, radiusPx);
        GradientDrawable mask = round(0xFFFFFFFF, radiusPx);
        return new RippleDrawable(ColorStateList.valueOf(0x22000000), content, mask);
    }

    static Typeface medium() {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    static Typeface black() {
        return Typeface.create("sans-serif-black", Typeface.NORMAL);
    }

    static TextView label(Context c, String text, float sp, int color, boolean med) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (med) t.setTypeface(medium());
        t.setIncludeFontPadding(false);
        return t;
    }

    /**
     * Student name with its pinyin trailing in smaller gray type, e.g.
     * "陈嘉禾   Chén Jiāhé". Names without pinyin are returned unchanged.
     */
    static CharSequence annotate(Context c, String name, String py) {
        if (py == null || py.length() == 0) return name;
        SpannableStringBuilder sb = new SpannableStringBuilder(name);
        int start = sb.length();
        sb.append("  ").append(py);
        sb.setSpan(new RelativeSizeSpan(0.72f), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new ForegroundColorSpan(SUB), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return sb;
    }

    static TextView pill(Context c, String text, int bgColor, int fgColor) {
        TextView t = label(c, text, 15.5f, fgColor, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(ripple(c, bgColor, dp(c, 27)));
        return t;
    }

    static TextView ghost(Context c, String text) {
        TextView t = label(c, text, 14f, INK, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(ripple(c, SOFT, dp(c, 14)));
        return t;
    }

    static String time(long t) {
        if (t <= 0) return "";
        return new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(new Date(t));
    }

    static String ago(long t) {
        if (t <= 0) return "还没点名";
        long d = System.currentTimeMillis() - t;
        if (d < 0) d = 0;
        if (d < 60000L) return "刚刚";
        if (d < 3600000L) return (d / 60000L) + " 分钟前";
        if (d < 86400000L) return (d / 3600000L) + " 小时前";
        if (d < 604800000L) return (d / 86400000L) + " 天前";
        return new SimpleDateFormat("MM-dd", Locale.CHINA).format(new Date(t));
    }

    /** Circle with a check or cross that animates in. */
    static class MarkDot extends View {
        static final int NONE = 0;
        static final int YES = 1;
        static final int NO = 2;

        private int status = NONE;
        private float p = 0f;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        MarkDot(Context c) {
            super(c);
            ring.setStyle(Paint.Style.STROKE);
            ring.setColor(LINE_STRONG);
            glyph.setStyle(Paint.Style.STROKE);
            glyph.setStrokeCap(Paint.Cap.ROUND);
            glyph.setStrokeJoin(Paint.Join.ROUND);
            glyph.setColor(Color.WHITE);
        }

        int status() {
            return status;
        }

        void setStatus(int s) {
            setStatus(s, true);
        }

        void setStatus(int s, boolean animate) {
            if (s == status) {
                invalidate();
                return;
            }
            status = s;
            float target = s == NONE ? 0f : 1f;
            if (!animate) {
                p = target;
                invalidate();
                return;
            }
            ValueAnimator a = ValueAnimator.ofFloat(p, target);
            a.setDuration(220);
            a.setInterpolator(new OvershootInterpolator(1.4f));
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator an) {
                    p = ((Float) an.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            a.start();
        }

        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float cx = w / 2f;
            float cy = h / 2f;
            float r = Math.min(w, h) / 2f - dp(getContext(), 1.5f);
            if (status == NONE) {
                ring.setStrokeWidth(dp(getContext(), 1.5f));
                c.drawCircle(cx, cy, r - ring.getStrokeWidth() / 2f, ring);
                return;
            }
            float e = Math.min(1f, p);
            fill.setColor(status == YES ? GREEN : RED);
            fill.setAlpha((int) (255 * e));
            float rr = r * (0.72f + 0.28f * e);
            c.drawCircle(cx, cy, rr, fill);

            float ga = Math.max(0f, (p - 0.3f) / 0.7f);
            glyph.setAlpha((int) (255 * Math.min(1f, ga)));
            glyph.setStrokeWidth(r * 0.17f);
            path.reset();
            if (status == YES) {
                path.moveTo(cx - r * 0.34f, cy + r * 0.02f);
                path.lineTo(cx - r * 0.09f, cy + r * 0.27f);
                path.lineTo(cx + r * 0.37f, cy - r * 0.25f);
            } else {
                path.moveTo(cx - r * 0.24f, cy - r * 0.24f);
                path.lineTo(cx + r * 0.24f, cy + r * 0.24f);
                path.moveTo(cx + r * 0.24f, cy - r * 0.24f);
                path.lineTo(cx - r * 0.24f, cy + r * 0.24f);
            }
            c.drawPath(path, glyph);
        }
    }

    /** Thin animated progress bar. */
    static class Bar extends View {
        private float shown = 0f;
        private float target = 0f;
        private int color = GREEN;
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF();

        Bar(Context c) {
            super(c);
            track.setColor(LINE);
        }

        void setColor(int col) {
            color = col;
            invalidate();
        }

        void setProgress(float v) {
            setProgress(v, true);
        }

        void setProgress(float v, boolean animate) {
            v = Math.max(0f, Math.min(1f, v));
            target = v;
            if (!animate) {
                shown = v;
                invalidate();
                return;
            }
            ValueAnimator a = ValueAnimator.ofFloat(shown, v);
            int dur = (int) Math.min(400, 160 + Math.abs(v - shown) * 500);
            a.setDuration(dur);
            a.setInterpolator(new DecelerateInterpolator());
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator an) {
                    shown = ((Float) an.getAnimatedValue()).floatValue();
                    invalidate();
                }
            });
            a.start();
        }

        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            float r = h / 2f;
            rf.set(0, 0, w, h);
            c.drawRoundRect(rf, r, r, track);
            float fw = Math.max(h, w * shown);
            if (shown > 0f) {
                rf.set(0, 0, fw, h);
                fill.setColor(color);
                c.drawRoundRect(rf, r, r, fill);
            }
        }
    }
}
