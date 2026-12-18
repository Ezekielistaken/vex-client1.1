package com.vexclient.gui;

import com.vexclient.feature.Category;
import com.vexclient.feature.Feature;
import com.vexclient.feature.Features;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * VEX Client radial menu.
 *
 * - Bubbles spiral out from the middle when opened and back in when closed.
 * - Your flossing character sits in the center.
 * - Click a bubble to open its module panel; click a module row to toggle it.
 * - Right Shift (handled in VexClient) or Esc closes it with an animation.
 */
public class VexMenuScreen extends Screen {
    private static final float OPEN_DUR = 0.65f;
    private static final float CLOSE_DUR = 0.28f;

    private static final int ACCENT = 0x8B5CF6;
    private static final int ACCENT2 = 0xC4B5FD;
    private static final int BG = 0x0D0A1A;

    private static final float[][] SPARKS = makeSparks();

    private final long openedAt = System.nanoTime();
    private long lastFrame = openedAt;
    private float time;
    private float lin;   // linear open progress 0..1
    private float fade;  // quick fade 0..1

    private boolean closing;
    private boolean finished;
    private long closeStart;
    private float closeFrom = 1f;

    private Category selected;
    private Category panelCat;
    private float panelAnim;

    private final int count = Category.values().length;
    private final float[] hover = new float[count];
    private final float[] bubbleX = new float[count];
    private final float[] bubbleY = new float[count];
    private final float[] bubbleR = new float[count];
    private final List<int[]> rows = new ArrayList<>();

    private int lastMx;
    private int lastMy;

    // layout (recomputed every frame)
    private int cx;
    private int cy;
    private int ringR;
    private int br;
    private int panelW;

    public VexMenuScreen() {
        super(Text.literal("VEX Client"));
    }

    private static float[][] makeSparks() {
        Random r = new Random(1337L);
        float[][] out = new float[20][4];
        for (float[] s : out) {
            s[0] = r.nextFloat();
            s[1] = r.nextFloat();
            s[2] = r.nextFloat();
            s[3] = 0.4f + r.nextFloat() * 0.6f;
        }
        return out;
    }

    // ------------------------------------------------------------ screen api

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (!closing) {
            closing = true;
            closeStart = System.nanoTime();
            closeFrom = Math.max(0.05f, lin);
        }
    }

    @Override
    public void tick() {
        if (finished && client != null) {
            finished = false;
            client.setScreen(null);
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // we paint our own backdrop in render()
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) {
            return true;
        }
        // bubbles
        for (int i = 0; i < count; i++) {
            if (bubbleR[i] > 4f && Math.hypot(lastMx - bubbleX[i], lastMy - bubbleY[i]) <= bubbleR[i]) {
                Category c = Category.values()[i];
                if (selected == c) {
                    selected = null;
                } else {
                    selected = c;
                    panelCat = c;
                }
                return true;
            }
        }
        // module rows
        for (int[] row : rows) {
            if (lastMx >= row[0] && lastMx < row[0] + row[2] && lastMy >= row[1] && lastMy < row[1] + row[3]) {
                Features.ALL.get(row[4]).toggle();
                Features.save();
                return true;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- render

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1.0e9f);
        lastFrame = now;
        time = (now - openedAt) / 1.0e9f;

        if (closing) {
            float ct = (now - closeStart) / 1.0e9f / CLOSE_DUR;
            lin = closeFrom * (1f - Draw.clamp01(ct));
            if (ct >= 1f) {
                finished = true;
            }
        } else {
            lin = Draw.clamp01(time / OPEN_DUR);
        }
        fade = Draw.clamp01(lin * 1.6f);
        lastMx = mouseX;
        lastMy = mouseY;

        panelAnim += ((selected != null ? 1f : 0f) - panelAnim) * Math.min(1f, dt * 9f);
        float pe = Draw.smooth(panelAnim);

        layout(pe);
        rows.clear();

        drawBackdrop(ctx);
        drawRing(ctx);
        if (Features.SPARKLES.enabled) {
            drawSparkles(ctx);
        }
        drawDancer(ctx);
        drawBubbles(ctx, mouseX, mouseY, dt);
        drawPanel(ctx, mouseX, mouseY, dt, pe);
        drawTitle(ctx);

        ctx.drawCenteredTextWithShadow(textRenderer, "Right Shift to close",
                width / 2, height - 14, Draw.argb(0xFFFFFF, 0.35f * fade));
    }

    private void layout(float pe) {
        int w = width;
        int h = height;
        ringR = (int) Math.min(Math.min(h * 0.33f, w * 0.27f), (h - 120f) / 2.4f);
        ringR = Math.max(ringR, 56);
        br = Math.max(19, Math.min(34, Math.round(ringR * 0.21f)));
        panelW = Math.round(Math.max(130f, Math.min(176f, w * 0.28f)));
        float shift = (panelW + 18) / 2f * pe;
        cx = Math.round(w / 2f - shift);
        cx = Math.max(cx, ringR + br + 6);
        cy = Math.round(h * 0.5f - 18f);
    }

    private void drawBackdrop(DrawContext ctx) {
        ctx.fillGradient(0, 0, width, height,
                Draw.argb(0x1A0B38, 0.62f * fade), Draw.argb(0x020106, 0.86f * fade));

        float gr = (ringR + br) * (0.55f + 0.45f * Draw.easeOutCubic(fade));
        for (int i = 0; i < 4; i++) {
            Draw.circle(ctx, cx, cy, Math.round(gr * (1f - i * 0.16f)), Draw.argb(ACCENT, 0.045f * fade));
        }
    }

    private void drawRing(DrawContext ctx) {
        float rp = Draw.easeOutCubic(Draw.clamp01(lin * 1.3f));
        int rr = Math.round(ringR * (0.35f + 0.65f * rp));
        Draw.ring(ctx, cx, cy, rr, 2, Draw.argb(0xFFFFFF, 0.10f * fade));
        Draw.ring(ctx, cx, cy, Math.max(1, rr - 5), 1, Draw.argb(ACCENT, 0.18f * fade));

        int dots = 64;
        for (int k = 0; k < dots; k++) {
            double ang = k * (Math.PI * 2.0 / dots) + time * 0.25;
            float pulse = 0.5f + 0.5f * (float) Math.sin(ang * 4.0 - time * 2.2);
            int x = cx + (int) Math.round(Math.cos(ang) * (rr + 7));
            int y = cy + (int) Math.round(Math.sin(ang) * (rr + 7));
            ctx.fill(x, y, x + 2, y + 2, Draw.argb(ACCENT2, (0.05f + 0.35f * pulse * pulse) * fade));
        }
    }

    private void drawSparkles(DrawContext ctx) {
        for (float[] s : SPARKS) {
            float tw = 0.5f + 0.5f * (float) Math.sin(time * (1.2f + s[2]) + s[2] * 10f);
            int x = Math.round(s[0] * width);
            int y = Math.round(s[1] * height);
            Draw.sparkle(ctx, x, y, 2 + Math.round(s[3] * 3f * tw), 0.85f * tw * fade, 0xFFFFFF);
        }
    }

    private void drawDancer(DrawContext ctx) {
        if (!Features.DANCER.enabled || fade < 0.04f) {
            return;
        }
        float freeR = ringR - br - 8;
        float ds = Math.max(1.5f, freeR * 1.55f / 32f)
                * (0.5f + 0.5f * Draw.easeOutBack(Draw.clamp01(lin * 1.25f)));
        FlossDancer.draw(ctx, client, cx, cy, ds, time);
    }

    private void drawBubbles(DrawContext ctx, int mouseX, int mouseY, float dt) {
        Category[] cats = Category.values();
        Matrix3x2fStack m = ctx.getMatrices();

        for (int i = 0; i < count; i++) {
            Category cat = cats[i];
            float local = Draw.clamp01((lin - i * 0.045f) / 0.55f);
            float pop = Draw.easeOutBack(local);
            float alpha = Draw.clamp01(local * 1.8f);
            double ang = -Math.PI / 2.0 + i * (Math.PI * 2.0 / count) - (1f - Draw.easeOutCubic(local)) * 0.9;
            float dist = ringR * Draw.easeOutCubic(local);
            float bx = cx + (float) Math.cos(ang) * dist;
            float by = cy + (float) Math.sin(ang) * dist;

            boolean over = !closing && local >= 1f && Math.hypot(mouseX - bx, mouseY - by) <= br;
            hover[i] += ((over ? 1f : 0f) - hover[i]) * Math.min(1f, dt * 14f);
            float hv = hover[i];
            boolean sel = cat == selected;

            float s = Math.max(0.01f, pop) * (1f + 0.10f * hv + (sel ? 0.06f : 0f));
            bubbleX[i] = bx;
            bubbleY[i] = by;
            bubbleR[i] = br * s;

            int accent = sel ? ACCENT2 : ACCENT;
            float boost = sel ? 0.12f : 0f;

            m.pushMatrix();
            m.translate(bx, by);
            m.scale(s, s);

            Draw.circle(ctx, 0, 0, br + 7, Draw.argb(accent, (0.06f + 0.16f * hv + boost) * alpha));
            Draw.circle(ctx, 0, 0, br + 3, Draw.argb(accent, (0.08f + 0.14f * hv + boost) * alpha));
            Draw.circle(ctx, 0, 0, br + 1,
                    Draw.argb(sel || hv > 0.5f ? accent : 0xFFFFFF, (0.55f + 0.45f * hv) * alpha));
            Draw.circle(ctx, 0, 0, br, Draw.argb(0x0E0A1C, 0.96f * alpha));
            Draw.circle(ctx, 0, -br / 5, br - 6, Draw.argb(0x2B2150, 0.45f * alpha));

            if (alpha > 0.55f) {
                int iconY = -Math.round(br * 0.62f);
                ctx.drawItem(new ItemStack(cat.icon), -8, iconY);

                String label = cat.label;
                float tw = Math.max(1, textRenderer.getWidth(label));
                float ls = Math.min(0.85f, (br * 1.75f) / tw);
                m.pushMatrix();
                m.translate(0f, iconY + 18f);
                m.scale(ls, ls);
                ctx.drawCenteredTextWithShadow(textRenderer, label, 0, 0,
                        Draw.argb(0xFFFFFF, 0.8f + 0.2f * hv));
                m.popMatrix();
            }
            m.popMatrix();
        }
    }

    private void drawPanel(DrawContext ctx, int mx, int my, float dt, float pe) {
        if (pe < 0.02f || panelCat == null) {
            return;
        }
        List<Feature> list = Features.of(panelCat);
        final int rowH = 24;
        final int head = 30;
        int bodyH = list.isEmpty() ? 46 : list.size() * rowH + 4;
        int foot = list.isEmpty() ? 0 : 16;
        int ph = head + bodyH + foot + 6;
        int px = cx + ringR + br + 16 + Math.round((1f - pe) * 26f);
        px = Math.min(px, width - panelW - 6);
        int py = cy - ph / 2;
        float a = pe * fade;

        Draw.roundRect(ctx, px - 1, py - 1, panelW + 2, ph + 2, 9, Draw.argb(ACCENT, 0.50f * a));
        Draw.roundRect(ctx, px, py, panelW, ph, 8, Draw.argb(BG, 0.95f * a));
        ctx.drawTextWithShadow(textRenderer, Text.literal(panelCat.label).formatted(Formatting.BOLD),
                px + 12, py + 11, Draw.argb(0xFFFFFF, a));
        ctx.fill(px + 12, py + head - 5, px + panelW - 12, py + head - 4, Draw.argb(ACCENT, 0.55f * a));

        if (list.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, "No modules yet",
                    px + panelW / 2, py + head + 8, Draw.argb(0xFFFFFF, 0.8f * a));
            ctx.drawCenteredTextWithShadow(textRenderer, "Coming soon",
                    px + panelW / 2, py + head + 22, Draw.argb(ACCENT2, 0.7f * a));
            return;
        }

        String hoverDesc = null;
        for (int j = 0; j < list.size(); j++) {
            Feature f = list.get(j);
            int ry = py + head + j * rowH;
            boolean over = pe > 0.8f && !closing
                    && mx >= px + 4 && mx < px + panelW - 4 && my >= ry && my < ry + rowH - 2;
            if (over) {
                Draw.roundRect(ctx, px + 4, ry, panelW - 8, rowH - 2, 5, Draw.argb(ACCENT, 0.16f * a));
                hoverDesc = f.description;
            }
            f.anim += ((f.enabled ? 1f : 0f) - f.anim) * Math.min(1f, dt * 14f);

            ctx.drawTextWithShadow(textRenderer, f.name, px + 12, ry + 7,
                    Draw.argb(0xFFFFFF, (0.65f + 0.35f * f.anim) * a));

            int tw = 26;
            int th = 12;
            int tx = px + panelW - 12 - tw;
            int ty = ry + (rowH - 2 - th) / 2;
            Draw.roundRect(ctx, tx, ty, tw, th, 6, Draw.argb(Draw.mix(0x3B3556, ACCENT, f.anim), a));
            Draw.circle(ctx, tx + 6 + Math.round(f.anim * 14f), ty + th / 2, 5, Draw.argb(0xFFFFFF, a));

            if (pe > 0.7f) {
                rows.add(new int[]{px + 4, ry, panelW - 8, rowH - 2, Features.ALL.indexOf(f)});
            }
        }

        String desc = hoverDesc != null ? hoverDesc : "Click a module to toggle it";
        ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(desc, panelW - 24),
                px + 12, py + ph - 17, Draw.argb(0xB8B0D6, 0.8f * a));
    }

    private void drawTitle(DrawContext ctx) {
        float ta = Draw.easeOutCubic(fade);
        int ty = cy + ringR + br + 12 + Math.round((1f - ta) * 16f);
        Matrix3x2fStack m = ctx.getMatrices();

        Text[] letters = {
                Text.literal("V").formatted(Formatting.BOLD),
                Text.literal("E").formatted(Formatting.BOLD),
                Text.literal("X").formatted(Formatting.BOLD)
        };
        int[] cols = {0xC4B5FD, 0xA78BFA, 0x8B5CF6};
        int gap = 1;
        int total = -gap;
        for (Text t : letters) {
            total += textRenderer.getWidth(t) + gap;
        }

        m.pushMatrix();
        m.translate((float) cx, (float) ty);
        m.scale(4f, 4f);
        int x = -total / 2;
        for (int k = 0; k < letters.length; k++) {
            ctx.drawTextWithShadow(textRenderer, letters[k], x, 0, Draw.argb(cols[k], ta));
            x += textRenderer.getWidth(letters[k]) + gap;
        }
        m.popMatrix();

        String sub = "C L I E N T";
        int sw = textRenderer.getWidth(sub);
        int sy = ty + 40;
        ctx.drawCenteredTextWithShadow(textRenderer, sub, cx, sy, Draw.argb(0xFFFFFF, 0.9f * ta));
        int lineW = 28;
        ctx.fill(cx - sw / 2 - 8 - lineW, sy + 4, cx - sw / 2 - 8, sy + 5, Draw.argb(ACCENT, 0.8f * ta));
        ctx.fill(cx + sw / 2 + 8, sy + 4, cx + sw / 2 + 8 + lineW, sy + 5, Draw.argb(ACCENT, 0.8f * ta));
    }
}
