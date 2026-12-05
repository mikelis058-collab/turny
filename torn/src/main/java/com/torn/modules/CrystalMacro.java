package com.torn.modules;

import com.torn.Module;
import com.torn.Setting;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

/** Hold right click on obsidian/bedrock: places a crystal and breaks it, repeatedly. */
public class CrystalMacro extends Module {
    private final Setting.Num minCps = add(new Setting.Num("Min CPS", 0, 30, 1, 12));
    private final Setting.Num maxCps = add(new Setting.Num("Max CPS", 0, 30, 1, 16));
    private final Setting.Bool obsOnly = add(new Setting.Bool("Obsidian/Bedrock Only", true));
    private final Setting.Bool topOnly = add(new Setting.Bool("Top Face Only", true));
    private final Setting.Bool needCrystal = add(new Setting.Bool("Require Crystal In Hand", true));
    private final Timer placeT = new Timer(), breakT = new Timer();
    private long nextP, nextB;

    public CrystalMacro() {
        super("Crystal Macro", "Hold right click to place and break crystals");
        addHumanize();
    }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        if (p == null || w == null || mc.currentScreen != null || mc.interactionManager == null) return;
        if (!mc.options.useKey.isPressed()) return;
        if (Math.max(minCps.get(), maxCps.get()) <= 0) return;   // 0 CPS = off
        if (needCrystal.get() && !p.getMainHandStack().isOf(Items.END_CRYSTAL)) return;

        if (mc.crosshairTarget instanceof EntityHitResult er && er.getEntity() instanceof EndCrystalEntity cr) {
            hit(cr);
            return;
        }
        if (!(mc.crosshairTarget instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return;

        BlockPos base = h.getBlockPos();
        BlockState bs = w.getBlockState(base);
        if (obsOnly.get() && !(bs.isOf(Blocks.OBSIDIAN) || bs.isOf(Blocks.BEDROCK))) return;
        if (topOnly.get() && h.getSide() != Direction.UP) return;

        List<EndCrystalEntity> list = w.getEntitiesByClass(EndCrystalEntity.class, new Box(base.up()), e -> true);
        if (!list.isEmpty()) { hit(list.get(0)); return; }

        if (!w.getBlockState(base.up()).isAir()) return;
        if (!placeT.passed(nextP)) return;
        placeT.reset();
        nextP = cpsDelay();
        if (skipRoll()) return;
        mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, h);
        p.swingHand(Hand.MAIN_HAND);
    }

    /** Random delay between actions, picked from the Min/Max CPS sliders. */
    private long cpsDelay() {
        double lo = Math.min(minCps.get(), maxCps.get()), hi = Math.max(minCps.get(), maxCps.get());
        double cps = Math.max(0.5, lo + RNG.nextDouble() * (hi - lo));
        return jittered(1000.0 / cps);
    }

    private void hit(EndCrystalEntity cr) {
        if (!breakT.passed(nextB)) return;
        breakT.reset();
        nextB = cpsDelay();
        if (skipRoll()) return;
        mc.interactionManager.attackEntity(mc.player, cr);
        mc.player.swingHand(Hand.MAIN_HAND);
    }
}
