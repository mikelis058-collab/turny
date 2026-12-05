package com.torn;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

public final class Hud {
    private static long last = System.nanoTime();

    public static void render(DrawContext c, RenderTickCounter tc) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float dt = Math.min((now - last) / 1e9f, 0.1f);
        last = now;
        if (mc.player == null) return;

        if (mc.currentScreen == null) ModuleManager.onFrame(dt);
        if (mc.options.hudHidden) return;

        TextRenderer tr = mc.textRenderer;
        int accent = Theme.accent();

        String title = "Torn Macros";
        int tw = tr.getWidth(title) + 22;
        Gfx.rr(c, 6, 6, tw, 18, 7, 0xB0000000);
        Gfx.rr(c, 12, 12, 6, 6, 3, accent);
        c.drawText(tr, title, 22, 11, 0xFFFFFFFF, false);

        List<Module> on = new ArrayList<>();
        for (Module m : ModuleManager.modules) if (m.enabled && !m.isAction()) on.add(m);
        on.sort((a, b) -> tr.getWidth(b.name) - tr.getWidth(a.name));
        int y = 6, right = c.getScaledWindowWidth() - 6;
        for (Module m : on) {
            int w = tr.getWidth(m.name) + 16;
            Gfx.rr(c, right - w, y, w, 16, 6, 0xA0000000);
            Gfx.rr(c, right - 6, y + 5, 3, 6, 1, accent);
            c.drawText(tr, m.name, right - w + 6, y + 4, 0xFFFFFFFF, false);
            y += 19;
        }
    }
    private Hud() {}
}
