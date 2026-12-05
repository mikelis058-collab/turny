package com.torn;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TornMacros implements ClientModInitializer {
    public static final String ID = "tornmacros";
    public static final Logger LOG = LoggerFactory.getLogger("TornMacros");
    private static boolean rsDown;
    private static long lastRsTap;
    private static final long DOUBLE_TAP_MS = 350;

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        ClientTickEvents.END_CLIENT_TICK.register(TornMacros::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(c -> ModuleManager.save());
        HudElementRegistry.addLast(Identifier.of(ID, "hud"), Hud::render);
    }

    private static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        long win = Gfx.win();

        boolean rs = GLFW.glfwGetKey(win, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (rs && !rsDown && mc.currentScreen == null) {
            long now = System.currentTimeMillis();
            if (now - lastRsTap <= DOUBLE_TAP_MS) {
                lastRsTap = 0;
                mc.setScreen(new com.torn.gui.ClickGui());
            } else {
                lastRsTap = now;
            }
        }
        rsDown = rs;

        for (Module m : ModuleManager.modules) {
            if (m.key >= 0) {
                boolean d = GLFW.glfwGetKey(win, m.key) == GLFW.GLFW_PRESS;
                if (d && !m.keyDown && mc.currentScreen == null) { if (m.isAction()) m.onPress(); else m.toggle(); }
                m.keyDown = d;
            }
            if (m.enabled || m.isAction()) {
                try { m.onTick(); } catch (Throwable t) { LOG.error("onTick " + m.name, t); }
            }
        }
        ModuleManager.autosave();
    }
}
