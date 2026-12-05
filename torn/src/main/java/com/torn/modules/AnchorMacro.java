package com.torn.modules;

import com.torn.Module;
import com.torn.ModuleManager;
import com.torn.Setting;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** You place an anchor; it charges with glowstone and explodes it, looking at the anchor server-side. */
public class AnchorMacro extends Module {
    private final Setting.Num chargeDelay = add(new Setting.Num("Charge Delay (ms)", 0, 500, 5, 40));
    private final Setting.Num explodeDelay = add(new Setting.Num("Explode Delay (ms)", 0, 500, 5, 40));
    private final Setting.Num charges = add(new Setting.Num("Charges", 1, 4, 1, 1));
    private final Setting.Num explodeSlot = add(new Setting.Num("Explode Slot (0=auto)", 0, 9, 1, 0));
    private final Setting.Num range = add(new Setting.Num("Range", 2, 6, 0.5, 4.5));
    private final Setting.Bool serverLook = add(new Setting.Bool("Server-Side Look", true));

    private enum Step { CHARGE, SWAP_OUT, EXPLODE }
    private BlockPos target, pending;
    private int pendingTicks, sent;
    private long swapStart;
    private boolean looked;
    private Step step = Step.CHARGE;
    private final Timer timer = new Timer();

    public AnchorMacro() {
        super("Anchor Macro", "Auto charges and explodes anchors you place");
        addHumanize();
    }

    @Override public void onDisable() { reset(); }

    private void reset() {
        if (looked && mc.player != null) sendLook(mc.player.getYaw(), mc.player.getPitch());
        looked = false;
        target = null; pending = null; sent = 0; step = Step.CHARGE;
    }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        if (p == null || w == null || mc.currentScreen != null || mc.interactionManager == null) { reset(); return; }

        if (target == null) { detectPlace(p, w); return; }

        BlockState st = w.getBlockState(target);
        Vec3d center = Vec3d.ofCenter(target);
        if (!st.isOf(Blocks.RESPAWN_ANCHOR) || p.getEyePos().distanceTo(center) > range.get() + 1.0) { reset(); return; }

        if (serverLook.get()) {
            float[] r = rotTo(center);
            sendLook(r[0], r[1]);
            looked = true;
        }

        int ch = st.get(RespawnAnchorBlock.CHARGES);
        switch (step) {
            case CHARGE -> {
                if (ch >= charges.getInt()) { step = Step.SWAP_OUT; timer.reset(); swapStart = System.currentTimeMillis(); return; }
                long d = jittered(chargeDelay.get());
                if (sent > 0) d = Math.max(d, 120);   // wait for the server before re-sending
                if (!timer.passed(d)) return;
                if (skipRoll()) { timer.reset(); return; }
                int slot = findGlow(p);
                if (slot < 0) { reset(); return; }
                p.getInventory().setSelectedSlot(slot);
                interact();
                sent++;
                timer.reset();
            }
            case SWAP_OUT -> {
                SafeAnchor sa = ModuleManager.get(SafeAnchor.class);
                if (sa != null && sa.enabled && !sa.isShielded(target) && System.currentTimeMillis() - swapStart < 1200) return;
                if (!timer.passed(jittered(explodeDelay.get()))) return;
                int slot = explodeSlot.getInt() > 0 ? explodeSlot.getInt() - 1 : findNonGlow(p);
                p.getInventory().setSelectedSlot(slot);
                step = Step.EXPLODE;
            }
            case EXPLODE -> {
                interact();
                reset();
            }
        }
    }

    private void detectPlace(ClientPlayerEntity p, ClientWorld w) {
        if (pending == null) {
            if (p.getMainHandStack().isOf(Items.RESPAWN_ANCHOR) && mc.options.useKey.isPressed()
                    && mc.crosshairTarget instanceof BlockHitResult h && h.getType() == HitResult.Type.BLOCK) {
                pending = h.getBlockPos().offset(h.getSide());
                pendingTicks = 0;
            }
            return;
        }
        if (w.getBlockState(pending).isOf(Blocks.RESPAWN_ANCHOR)) {
            target = pending; pending = null; step = Step.CHARGE; sent = 0; timer.reset();
        } else if (++pendingTicks > 10) {
            pending = null;
        }
    }

    private void interact() {
        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(target).add(0, 0.5, 0), Direction.UP, target, false);
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    private int findGlow(ClientPlayerEntity p) {
        for (int i = 0; i < 9; i++) if (p.getInventory().getStack(i).isOf(Items.GLOWSTONE)) return i;
        return -1;
    }
    private int findNonGlow(ClientPlayerEntity p) {
        for (int i = 0; i < 9; i++) if (!p.getInventory().getStack(i).isOf(Items.GLOWSTONE)) return i;
        return p.getInventory().getSelectedSlot();
    }
}
