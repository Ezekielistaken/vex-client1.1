package com.vexclient.gui;

import net.minecraft.client.gui.DrawContext;

/**
 * Small 2D drawing + easing helpers built only on DrawContext.fill(...)
 * so they stay compatible across rendering changes.
 */
public final class Draw {
    private Draw() {
    }

    // ---------------------------------------------------------------- math

    public static float clamp01(float v) {
        return v < 0f ? 0f : Math.min(v, 1f);
    }

    public static float easeOutCubic(float x) {
        float t = 1f - clamp01(x);
        return 1f - t * t * t;
    }

    public static float easeOutBack(float x) {
        x = clamp01(x);
        float c1 = 1.70158f;
        float c3 = c1 + 1f;
        float t = x - 1f;
        return 1f + c3 * t * t * t + c1 * t * t;
    }

    public static float smooth(float x) {
        x = clamp01(x);
        return x * x * (3f - 2f * x);
    }

    // --------------------------------------------------------------- colors

    /** Builds an ARGB color from an RGB value and a 0..1 alpha. */
    public static int argb(int rgb, float alpha) {
        int a = (int) (clamp01(alpha) * 255f + 0.5f);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public static int mix(int rgbA, int rgbB, float t) {
        t = clamp01(t);
        int r = (int) (((rgbA >> 16) & 0xFF) * (1f - t) + ((rgbB >> 16) & 0xFF) * t);
        int g = (int) (((rgbA >> 8) & 0xFF) * (1f - t) + ((rgbB >> 8) & 0xFF) * t);
        int b = (int) ((rgbA & 0xFF) * (1f - t) + (rgbB & 0xFF) * t);
        return (r << 16) | (g << 8) | b;
    }

    // --------------------------------------------------------------- shapes

    /** Filled circle with softened (anti-aliased) left/right edges. */
    public static void circle(DrawContext c, int cx, int cy, int r, int argb) {
        if (r <= 0) {
            return;
        }
        int alpha = argb >>> 24;
        int rgb = argb & 0xFFFFFF;
        for (int dy = -r; dy < r; dy++) {
            double yy = dy + 0.5;
            double dx = Math.sqrt(Math.max(0.0, (double) r * r - yy * yy));
            int full = (int) Math.floor(dx);
            double frac = dx - full;
            int y = cy + dy;
            if (full > 0) {
                c.fill(cx - full, y, cx + full, y + 1, argb);
            }
            if (frac > 0.08) {
                int edge = ((int) (alpha * frac) << 24) | rgb;
                c.fill(cx - full - 1, y, cx - full, y + 1, edge);
                c.fill(cx + full, y, cx + full + 1, y + 1, edge);
            }
        }
    }

    /** Ring (circle outline) of the given thickness. */
    public static void ring(DrawContext c, int cx, int cy, int r, int thickness, int argb) {
        if (r <= 0) {
            return;
        }
        int rin = Math.max(0, r - thickness);
        for (int dy = -r; dy < r; dy++) {
            double yy = dy + 0.5;
            int outer = (int) Math.round(Math.sqrt(Math.max(0.0, (double) r * r - yy * yy)));
            int y = cy + dy;
            if (Math.abs(yy) >= rin) {
                c.fill(cx - outer, y, cx + outer, y + 1, argb);
            } else {
                int inner = (int) Math.round(Math.sqrt(Math.max(0.0, (double) rin * rin - yy * yy)));
                c.fill(cx - outer, y, cx - inner, y + 1, argb);
                c.fill(cx + inner, y, cx + outer, y + 1, argb);
            }
        }
    }

    public static void roundRect(DrawContext c, int x, int y, int w, int h, int r, int argb) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int i = 0; i < h; i++) {
            int inset = 0;
            int j = -1;
            if (i < r) {
                j = i;
            } else if (i >= h - r) {
                j = h - 1 - i;
            }
            if (j >= 0) {
                double d = r - j - 0.5;
                inset = r - (int) Math.round(Math.sqrt(Math.max(0.0, (double) r * r - d * d)));
            }
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, argb);
        }
    }

    /** A little four-point twinkle. */
    public static void sparkle(DrawContext c, int x, int y, int size, float alpha, int rgb) {
        c.fill(x, y, x + 1, y + 1, argb(rgb, alpha));
        for (int k = 1; k <= size; k++) {
            int col = argb(rgb, alpha * (1f - (k - 1) / (float) size) * 0.8f);
            c.fill(x + k, y, x + k + 1, y + 1, col);
            c.fill(x - k, y, x - k + 1, y + 1, col);
            c.fill(x, y + k, x + 1, y + k + 1, col);
            c.fill(x, y - k, x + 1, y - k + 1, col);
        }
    }
}
