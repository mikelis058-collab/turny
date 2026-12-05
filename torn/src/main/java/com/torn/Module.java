package com.torn;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;

public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();
    protected static final Random RNG = new Random();

    /** Last entity you attacked (set by Trigger Bot, Shield Bonk, and manual clicks). */
    public static int lastAttackId = -1;
    public static long lastAttackTime;
    public static void markAttack(int id) { lastAttackId = id; lastAttackTime = System.currentTimeMillis(); }

    public final String name, description;
    public boolean enabled;
    public int key = -1;          // -1 = no keybind
    public boolean keyDown;       // internal edge detection
    public boolean expanded;      // GUI
    public float anim;            // GUI toggle animation
    public final List<Setting> settings = new ArrayList<>();

    private Setting.Bool humanize;
    private Setting.Num jitter, skip;

    protected Module(String name, String description) { this.name = name; this.description = description; }

    public void toggle() {
        enabled = !enabled;
        if (enabled) onEnable(); else onDisable();
        ModuleManager.markDirty();
    }
    /** Action modules run on a key press instead of toggling on/off. */
    public boolean isAction() { return false; }
    public void onPress() {}
    public void onEnable() {}
    public void onDisable() {}
    public void onTick() {}
    public void onFrame(float dt) {}

    protected <S extends Setting> S add(S s) { settings.add(s); return s; }

    /** Adds the shared humanization settings (randomized timing + skip chance). */
    protected void addHumanize() {
        humanize = add(new Setting.Bool("Humanize", true));
        jitter = add(new Setting.Num("Timing Jitter %", 0, 60, 1, 20));
        skip = add(new Setting.Num("Skip Chance %", 0, 50, 1, 0));
    }

    protected boolean humanized() { return humanize != null && humanize.get(); }

    protected long jittered(double ms) {
        if (humanize == null || !humanize.get()) return (long) ms;
        double j = jitter.get() / 100.0;
        return Math.max(0, (long) (ms * (1 + (RNG.nextDouble() * 2 - 1) * j)));
    }

    protected boolean skipRoll() {
        return humanize != null && humanize.get() && RNG.nextDouble() * 100 < skip.get();
    }

    protected float[] rotTo(Vec3d t) {
        Vec3d e = mc.player.getEyePos();
        double dx = t.x - e.x, dy = t.y - e.y, dz = t.z - e.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, h));
        return new float[]{yaw, pitch};
    }

    /** Rotates what the server sees, without moving your camera. */
    protected void sendLook(float yaw, float pitch) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.getNetworkHandler() == null) return;
        mc.getNetworkHandler().sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(yaw, pitch, p.isOnGround(), p.horizontalCollision));
    }

    public static class Timer {
        private long t;
        public boolean passed(long ms) { return System.currentTimeMillis() - t >= ms; }
        public void reset() { t = System.currentTimeMillis(); }
    }
}
