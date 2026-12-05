package com.torn.modules;

import com.torn.Module;
import com.torn.Setting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Smooth, per-frame aim toward the best player target. */
public class AimAssist extends Module {
    private final Setting.Num range = add(new Setting.Num("Range", 2, 8, 0.5, 4.5));
    private final Setting.Num fov = add(new Setting.Num("FOV", 10, 360, 5, 90));
    private final Setting.Num speed = add(new Setting.Num("Speed", 1, 100, 1, 30));
    private final Setting.Mode point = add(new Setting.Mode("Aim Point", new String[]{"Head", "Chest"}, 1));
    private final Setting.Bool vertical = add(new Setting.Bool("Vertical", true));
    private final Setting.Bool onlyAttack = add(new Setting.Bool("Only While Attacking", false));
    private final Setting.Bool visibleOnly = add(new Setting.Bool("Visible Only", true));

    public AimAssist() {
        super("Aim Assist", "Smoothly aims at the closest enemy");
        addHumanize();
    }

    @Override
    public void onFrame(float dt) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.currentScreen != null) return;
        if (onlyAttack.get() && !mc.options.attackKey.isPressed()) return;

        PlayerEntity best = null;
        double bestAng = 1e9;
        float[] bestRot = null;
        for (PlayerEntity e : mc.world.getPlayers()) {
            if (e == p || !e.isAlive() || e.isSpectator()) continue;
            if (p.distanceTo(e) > range.get()) continue;
            if (visibleOnly.get() && !p.canSee(e)) continue;
            float[] r = rotTo(aimPoint(e));
            double dy = MathHelper.wrapDegrees(r[0] - p.getYaw());
            double dp = r[1] - p.getPitch();
            double ang = Math.hypot(dy, dp);
            if (ang > fov.get() / 2.0) continue;
            if (ang < bestAng) { bestAng = ang; best = e; bestRot = r; }
        }
        if (best == null) return;

        double k = speed.get() / 100.0 * 0.3;
        double f = 1.0 - Math.pow(1.0 - k, dt * 60.0);
        float dyaw = MathHelper.wrapDegrees(bestRot[0] - p.getYaw());
        float dpit = bestRot[1] - p.getPitch();
        if (Math.hypot(dyaw, dpit) < 0.2) return;

        p.setYaw(p.getYaw() + (float) (dyaw * f));
        if (vertical.get()) p.setPitch(MathHelper.clamp(p.getPitch() + (float) (dpit * f), -90f, 90f));
    }

    private Vec3d aimPoint(PlayerEntity e) {
        double y = point.is("Head") ? e.getEyeY() : e.getY() + e.getHeight() * 0.65;
        return new Vec3d(e.getX(), y, e.getZ());
    }
}
