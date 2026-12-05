package com.torn.modules;

import com.torn.Module;
import com.torn.Setting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

/**
 * Attacks whatever you are looking at.
 *  1.21: waits for the attack cooldown, one clean hit per swing.
 *  1.8 : spam clicks at a human-like, varying CPS.
 */
public class TriggerBot extends Module {
    private final Setting.Mode style = add(new Setting.Mode("Combat Style", new String[]{"1.21", "1.8"}, 0));
    private final Setting.Num cooldown = add(new Setting.Num("Cooldown % (1.21)", 50, 100, 1, 92));
    private final Setting.Num minCps = add(new Setting.Num("Min CPS (1.8)", 1, 20, 1, 8));
    private final Setting.Num maxCps = add(new Setting.Num("Max CPS (1.8)", 1, 20, 1, 12));
    private final Setting.Num hitChance = add(new Setting.Num("Hit Chance %", 0, 100, 1, 100));
    private final Setting.Num reaction = add(new Setting.Num("Reaction (ms)", 0, 400, 5, 60));
    private final Setting.Bool playersOnly = add(new Setting.Bool("Players Only", true));
    private final Setting.Bool pauseUsing = add(new Setting.Bool("Pause While Using Item", true));

    private int lastId = -1;
    private long acquiredAt, nextDelay;
    private double need = 0.92;
    private final Timer atk = new Timer();

    public TriggerBot() {
        super("Trigger Bot", "Auto attacks the entity under your crosshair");
        addHumanize();
        cooldown.visible = () -> style.is("1.21");
        minCps.visible = () -> style.is("1.8");
        maxCps.visible = () -> style.is("1.8");
    }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.currentScreen != null || mc.interactionManager == null) return;
        if (!(mc.crosshairTarget instanceof EntityHitResult r)) { lastId = -1; return; }
        Entity e = r.getEntity();
        if (!(e instanceof LivingEntity le) || !le.isAlive()) { lastId = -1; return; }
        if (playersOnly.get() && !(e instanceof PlayerEntity)) { lastId = -1; return; }

        long now = System.currentTimeMillis();
        if (e.getId() != lastId) { lastId = e.getId(); acquiredAt = now + jittered(reaction.get()); }
        if (now < acquiredAt) return;
        if (pauseUsing.get() && p.isUsingItem()) return;

        boolean ready = style.is("1.21")
                ? p.getAttackCooldownProgress(0f) >= need && atk.passed(100)
                : atk.passed(nextDelay);
        if (!ready) return;

        atk.reset();
        nextDelay = clickDelay();
        need = Math.min(1.0, Math.max(0.5, cooldown.get() / 100.0 + (humanized() ? (RNG.nextDouble() - 0.5) * 0.06 : 0)));
        if (RNG.nextDouble() * 100 >= hitChance.get() || skipRoll()) return;

        mc.interactionManager.attackEntity(p, e);
        p.swingHand(Hand.MAIN_HAND);
        markAttack(e.getId());
    }

    /** 1.8 click spacing: random CPS in your range, natural variation, rare hesitations. */
    private long clickDelay() {
        double lo = Math.min(minCps.get(), maxCps.get()), hi = Math.max(minCps.get(), maxCps.get());
        double cps = Math.max(1.0, lo + RNG.nextDouble() * (hi - lo));
        double d = 1000.0 / cps;
        if (humanized()) {
            d *= 1.0 + RNG.nextGaussian() * 0.12;
            if (RNG.nextDouble() < 0.04) d += 60 + RNG.nextDouble() * 140;   // occasional hesitation
        }
        return Math.max(25L, (long) d);
    }
}
