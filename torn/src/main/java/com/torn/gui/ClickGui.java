package com.torn.gui;

import com.torn.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * Black/white + accent GUI. All input is polled through GLFW so it does not depend on
 * Screen input method signatures (which change between Minecraft versions).
 */
public class ClickGui extends Screen {
    private static final int W = 470, H = 320, SIDE = 108;
    private static final String[] TABS = {"Combat", "Appearance"};

    private int tab = 0;
    private float scroll, scrollTarget, open = 0f;
    private boolean prevL, prevR;
    private final boolean[] prevKeys = new boolean[350];
    private com.torn.Module listening;
    private Setting.Num dragging;
    private int dragX, dragW;

    public ClickGui() { super(Text.literal("Torn Macros")); }

    @Override protected void init() {
        long w = Gfx.win();
        prevL = GLFW.glfwGetMouseButton(w, 0) == GLFW.GLFW_PRESS;
        prevR = GLFW.glfwGetMouseButton(w, 1) == GLFW.GLFW_PRESS;
        for (int k = 32; k <= 348; k++) prevKeys[k] = GLFW.glfwGetKey(w, k) == GLFW.GLFW_PRESS;
    }

    @Override public boolean shouldPause() { return false; }
    @Override public boolean shouldCloseOnEsc() { return listening == null; }
    @Override public void removed() { ModuleManager.save(); }

    @Override
    public boolean mouseScrolled(double mx, double my, double h, double v) {
        scrollTarget -= (float) (v * 28);
        return true;
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        TextRenderer tr = mc.textRenderer;
        long win = Gfx.win();

        boolean l = GLFW.glfwGetMouseButton(win, 0) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, 1) == GLFW.GLFW_PRESS;
        boolean cl = l && !prevL, cr = r && !prevR;
        prevL = l; prevR = r;
        if (!l) dragging = null;

        boolean closeNow = false;
        for (int k = 32; k <= 348; k++) {
            boolean down = GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS;
            boolean edge = down && !prevKeys[k];
            prevKeys[k] = down;
            if (!edge) continue;
            if (listening != null) {
                listening.key = (k == GLFW.GLFW_KEY_ESCAPE || k == GLFW.GLFW_KEY_BACKSPACE || k == GLFW.GLFW_KEY_DELETE) ? -1 : k;
                listening.keyDown = true;
                listening = null;
                ModuleManager.markDirty();
            } else if (k == GLFW.GLFW_KEY_RIGHT_SHIFT) {
                closeNow = true;
            }
        }
        if (closeNow) { close(); return; }

        open = Math.min(1f, open + 0.12f);
        int accent = Theme.accent();
        int x0 = (width - W) / 2, y0 = (height - H) / 2;

        c.fill(0, 0, width, height, ((int) (0x90 * open)) << 24);
        Gfx.rr(c, x0, y0, W, H, 12, 0xF4080808);

        // sidebar
        Gfx.rr(c, x0 + 6, y0 + 6, SIDE - 6, H - 12, 9, 0xFF101010);
        c.drawText(tr, "Torn Macros", x0 + 16, y0 + 18, 0xFFFFFFFF, false);
        Gfx.rr(c, x0 + 16, y0 + 31, 28, 2, 1, accent);
        for (int i = 0; i < TABS.length; i++) {
            int ty = y0 + 46 + i * 26;
            boolean sel = tab == i;
            boolean hov = in(mx, my, x0 + 12, ty, SIDE - 18, 22);
            Gfx.rr(c, x0 + 12, ty, SIDE - 18, 22, 7, sel ? Gfx.mix(0xFF101010, accent, 0.22f) : (hov ? 0xFF1A1A1A : 0xFF101010));
            Gfx.ctext(c, tr, TABS[i], x0 + 12, ty, SIDE - 18, 22, sel ? 0xFFFFFFFF : 0xFF9A9A9A);
            if (cl && hov) { tab = i; scroll = scrollTarget = 0; }
        }
        c.drawText(tr, "Esc: close", x0 + 16, y0 + H - 20, 0xFF555555, false);

        int cx = x0 + SIDE + 10, cy = y0 + 12, cw = W - SIDE - 22, ch = H - 24;
        boolean inView = in(mx, my, cx, cy, cw, ch);

        scroll += (scrollTarget - scroll) * 0.25f;
        c.enableScissor(cx, cy, cx + cw, cy + ch);
        int contentH = tab == 0 ? drawModules(c, tr, mx, my, l, cl, cr, inView, cx, cy, cw, accent)
                                : drawAppearance(c, tr, mx, my, l, cl, inView, cx, cy, cw, accent);
        c.disableScissor();

        float max = Math.max(0, contentH - ch + 4);
        scrollTarget = Math.max(0, Math.min(max, scrollTarget));
    }

    // ---------------------------------------------------------------- modules tab
    private int drawModules(DrawContext c, TextRenderer tr, int mx, int my, boolean l, boolean cl, boolean cr,
                            boolean inView, int cx, int cy, int cw, int accent) {
        int y = cy - (int) scroll;
        int top = y;
     for (com.torn.Module m : ModuleManager.modules) {
            int rowH = 30;
            boolean hov = inView && in(mx, my, cx, y, cw, rowH);
            Gfx.rr(c, cx, y, cw, rowH, 9, hov ? 0xFF181818 : 0xFF121212);
            m.anim += ((m.enabled ? 1f : 0f) - m.anim) * 0.25f;
            c.drawText(tr, m.name, cx + 12, y + 6, 0xFFFFFFFF, false);
            c.drawText(tr, m.description, cx + 12, y + 17, 0xFF777777, false);
            int px = cx + cw - 12 - 30, py = y + 8;
            boolean act = m.isAction();
            if (act) {
                String kn = keyName(m.key);
                c.drawText(tr, kn, cx + cw - 12 - tr.getWidth(kn), py + 3, 0xFF777777, false);
            } else {
                pill(c, px, py, m.anim, accent);
            }
            if (inView && cl && !act && in(mx, my, px, py, 30, 14)) m.toggle();
            else if (inView && (cl || cr) && hov) m.expanded = !m.expanded;
            y += rowH + 4;

            if (m.expanded) {
                int h = 26;
                for (Setting s : m.settings) {
                    if (!s.visible.getAsBoolean()) continue;
                    h += (s instanceof Setting.Num) ? 30 : 24;
                }
                h += 6;
                Gfx.rr(c, cx + 8, y, cw - 16, h, 9, 0xFF0C0C0C);
                int ix = cx + 20, iw = cw - 40, ry = y + 6;

                // keybind row
                c.drawText(tr, "Keybind", ix, ry + 6, 0xFFCFCFCF, false);
                int bw = 76, bx = ix + iw - 18 - bw - 4;
                boolean lis = listening == m;
                Gfx.rr(c, bx, ry + 1, bw, 18, 6, lis ? Gfx.mix(0xFF1C1C1C, accent, 0.3f) : 0xFF1C1C1C);
                Gfx.ctext(c, tr, lis ? "Press a key..." : keyName(m.key), bx, ry + 1, bw, 18, 0xFFFFFFFF);
                int xx = ix + iw - 18;
                Gfx.rr(c, xx, ry + 1, 18, 18, 6, m.key >= 0 ? 0xFF2A1616 : 0xFF141414);
                Gfx.ctext(c, tr, "x", xx, ry + 1, 18, 18, m.key >= 0 ? 0xFFFF6B6B : 0xFF444444);
                if (inView && cl) {
                    if (in(mx, my, bx, ry + 1, bw, 18)) listening = m;
                    else if (m.key >= 0 && in(mx, my, xx, ry + 1, 18, 18)) { m.key = -1; ModuleManager.markDirty(); }
                }
                ry += 26;

                for (Setting s : m.settings) {
                    if (!s.visible.getAsBoolean()) continue;
                    if (s instanceof Setting.Bool b) {
                        c.drawText(tr, b.name, ix, ry + 5, 0xFFCFCFCF, false);
                        float a = b.get() ? 1f : 0f;
                        pill(c, ix + iw - 30, ry + 2, a, accent);
                        if (inView && cl && in(mx, my, ix + iw - 30, ry + 2, 30, 14)) b.toggle();
                        ry += 24;
                    } else if (s instanceof Setting.Num n) {
                        c.drawText(tr, n.name, ix, ry + 2, 0xFFCFCFCF, false);
                        String v = n.text();
                        c.drawText(tr, v, ix + iw - tr.getWidth(v), ry + 2, 0xFFFFFFFF, false);
                        slider(c, n, ix, ry + 17, iw, mx, my, l, cl, inView, accent);
                        ry += 30;
                    } else if (s instanceof Setting.Mode md) {
                        c.drawText(tr, md.name, ix, ry + 5, 0xFFCFCFCF, false);
                        int mw = 84, mxx = ix + iw - mw;
                        Gfx.rr(c, mxx, ry + 1, mw, 18, 6, 0xFF1C1C1C);
                        Gfx.ctext(c, tr, md.get(), mxx, ry + 1, mw, 18, 0xFFFFFFFF);
                        if (inView && in(mx, my, mxx, ry + 1, mw, 18)) {
                            if (cl) md.cycle(1); else if (cr) md.cycle(-1);
                        }
                        ry += 24;
                    }
                }
                y += h + 4;
            }
        }
        return y + (int) scroll - top + 4;
    }

    // ---------------------------------------------------------------- appearance tab
    private int drawAppearance(DrawContext c, TextRenderer tr, int mx, int my, boolean l, boolean cl,
                               boolean inView, int cx, int cy, int cw, int accent) {
        int y = cy - (int) scroll;
        Gfx.rr(c, cx, y, cw, 118, 9, 0xFF121212);
        c.drawText(tr, "Accent Color", cx + 14, y + 10, 0xFFFFFFFF, false);
        c.drawText(tr, "Everything else stays black and white.", cx + 14, y + 22, 0xFF777777, false);
        for (int i = 0; i < Theme.NAMES.length; i++) {
            int sx = cx + 14 + i * 40, sy = y + 40;
            boolean sel = Theme.preset.index == i;
            if (sel) Gfx.rr(c, sx - 3, sy - 3, 32, 32, 10, 0xFFFFFFFF);
            Gfx.rr(c, sx, sy, 26, 26, 8, Theme.swatch(i));
            if (i == 6) Gfx.ctext(c, tr, "+", sx, sy, 26, 26, 0xFF000000);
            if (inView && cl && in(mx, my, sx, sy, 26, 26)) {
                Theme.preset.index = i;
                ModuleManager.markDirty();
            }
        }
        c.drawText(tr, "Custom Hue", cx + 14, y + 80, 0xFFCFCFCF, false);
        String hv = Theme.hue.text();
        c.drawText(tr, hv, cx + cw - 14 - tr.getWidth(hv), y + 80, 0xFFFFFFFF, false);
        slider(c, Theme.hue, cx + 14, y + 96, cw - 28, mx, my, l, cl, inView, accent);
        y += 126;

        Gfx.rr(c, cx, y, cw, 52, 9, 0xFF121212);
        c.drawText(tr, "Settings autosave and load on startup.", cx + 14, y + 12, 0xFFCFCFCF, false);
        c.drawText(tr, "Double-tap Right Shift to open. Right Shift or Esc closes.", cx + 14, y + 28, 0xFF777777, false);
        y += 56;
        return y + (int) scroll - cy;
    }

    // ---------------------------------------------------------------- widgets
    private void pill(DrawContext c, int x, int y, float a, int accent) {
        Gfx.rr(c, x, y, 30, 14, 7, Gfx.mix(0xFF2A2A2A, accent, a));
        Gfx.rr(c, x + 2 + (int) (16 * a), y + 2, 10, 10, 5, Gfx.mix(0xFFAAAAAA, 0xFF000000, a * 0.9f));
    }

    private void slider(DrawContext c, Setting.Num n, int x, int y, int w, int mx, int my, boolean l, boolean cl,
                        boolean inView, int accent) {
        Gfx.rr(c, x, y, w, 4, 2, 0xFF262626);
        int fill = (int) (w * n.pct());
        if (fill > 0) Gfx.rr(c, x, y, Math.max(4, fill), 4, 2, accent);
        Gfx.rr(c, x + fill - 4, y - 2, 8, 8, 4, 0xFFFFFFFF);
        if (inView && cl && in(mx, my, x - 4, y - 6, w + 8, 16)) {
            dragging = n; dragX = x; dragW = w;
        }
        if (dragging == n && l) {
            double p = Math.max(0, Math.min(1, (mx - dragX) / (double) dragW));
            n.set(n.min + p * (n.max - n.min));
        }
    }

    private static String keyName(int k) {
        if (k < 0) return "None";
        switch (k) {
            case 32: return "Space";
            case 256: return "Esc";
            case 257: return "Enter";
            case 258: return "Tab";
            case 262: return "Right";
            case 263: return "Left";
            case 264: return "Down";
            case 265: return "Up";
            case 340: return "L-Shift";
            case 344: return "R-Shift";
            case 341: return "L-Ctrl";
            case 345: return "R-Ctrl";
            case 342: return "L-Alt";
            case 346: return "R-Alt";
        }
        if (k >= 290 && k <= 301) return "F" + (k - 289);
        String n = GLFW.glfwGetKeyName(k, 0);
        return n != null ? n.toUpperCase() : "Key " + k;
    }
}
