package com.torn.modules;

import com.torn.Module;
import com.torn.Setting;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * Safe Anchor: when a charged anchor is near you, places a glowstone block on the side of the
 * anchor facing you, so the explosion is shielded from you.
 */
public class SafeAnchor extends Module {
    private final Setting.Num range = add(new Setting.Num("Anchor Range", 2, 6, 0.5, 4.5));
    private final Setting.Num reaction = add(new Setting.Num("Reaction (ms)", 0, 300, 5, 70));
    private final Setting.Num layers = add(new Setting.Num("Layers (1=feet, 2=+head)", 1, 2, 1, 1));
    private final Setting.Num maxReach = add(new Setting.Num("Max Reach", 3, 5, 0.1, 4.5));
    private final Setting.Bool serverLook = add(new Setting.Bool("Server-Side Look", true));
    private final Setting.Bool swapBack = add(new Setting.Bool("Swap Back To Old Slot", true));

    private BlockPos tracked;
    private long seenAt;
    private int tries;
    private boolean restore;
    private int tickN;
    private final Timer retry = new Timer();

    public SafeAnchor() {
        super("Safe Anchor", "Shields you from charged anchors with glowstone");
        addHumanize();
    }

    @Override public void onDisable() { tracked = null; }

    /** True if the cell(s) between the anchor and you already hold a solid block. */
    public boolean isShielded(BlockPos anchor) {
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        if (p == null || w == null) return true;
        Direction dir = dirTo(anchor);
        for (int i = 0; i < layers.getInt(); i++) {
            BlockPos t = anchor.offset(dir).up(i);
            if (!w.getBlockState(t).isSolidBlock(w, t)) return false;
        }
        return true;
    }

    private Direction dirTo(BlockPos anchor) {
        Vec3d c = Vec3d.ofCenter(anchor);
        return Direction.getFacing(mc.player.getX() - c.x, 0, mc.player.getZ() - c.z);
    }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        ClientWorld w = mc.world;
        if (p == null || w == null) return;
        if (restore) { sendLook(p.getYaw(), p.getPitch()); restore = false; }
        if (mc.currentScreen != null || mc.interactionManager == null) return;
        if ((tickN++ & 1) != 0) return;   // scan every other tick to stay lightweight

        BlockPos best = null;
        double bd = 1e9;
        int r = (int) Math.ceil(range.get());
        for (BlockPos bp : BlockPos.iterate(p.getBlockPos().add(-r, -r, -r), p.getBlockPos().add(r, r, r))) {
            BlockState s = w.getBlockState(bp);
            if (!s.isOf(Blocks.RESPAWN_ANCHOR) || s.get(RespawnAnchorBlock.CHARGES) < 1) continue;
            double d = p.getEyePos().distanceTo(Vec3d.ofCenter(bp));
            if (d > range.get() || d >= bd) continue;
            bd = d;
            best = bp.toImmutable();
        }
        if (best == null) { tracked = null; return; }

        if (!best.equals(tracked)) {
            tracked = best;
            seenAt = System.currentTimeMillis() + jittered(reaction.get());
            tries = 0;
        }
        if (isShielded(best)) return;
        if (System.currentTimeMillis() < seenAt || tries >= 3 || !retry.passed(150)) return;
        if (skipRoll()) { retry.reset(); return; }
        place(p, w, best);
    }

    private void place(ClientPlayerEntity p, ClientWorld w, BlockPos anchor) {
        Direction dir = dirTo(anchor);
        for (int i = 0; i < layers.getInt(); i++) {
            BlockPos t = anchor.offset(dir).up(i);
            BlockState ts = w.getBlockState(t);
            if (ts.isSolidBlock(w, t) || !ts.isReplaceable()) continue;
            if (p.getBoundingBox().intersects(new Box(t))) continue;   // can't place inside yourself
            BlockHitResult h = support(w, t, anchor);
            if (h == null) continue;
            if (p.getEyePos().distanceTo(h.getPos()) > maxReach.get()) continue;
            int slot = findGlow(p);
            if (slot < 0) return;

            int prev = p.getInventory().getSelectedSlot();
            if (serverLook.get()) {
                float[] rot = rotTo(h.getPos());
                sendLook(rot[0] + (RNG.nextFloat() - 0.5f) * 0.6f, rot[1] + (RNG.nextFloat() - 0.5f) * 0.6f);
                restore = true;
            }
            p.getInventory().setSelectedSlot(slot);
            mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, h);
            p.swingHand(Hand.MAIN_HAND);
            if (swapBack.get()) p.getInventory().setSelectedSlot(prev);
            tries++;
            retry.reset();
            return;
        }
    }

    /** Finds a solid neighbour (not the anchor) to click on so the block lands at t. */
    private BlockHitResult support(ClientWorld w, BlockPos t, BlockPos anchor) {
        Direction[] order = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP};
        for (Direction d : order) {
            BlockPos n = t.offset(d);
            if (n.equals(anchor)) continue;
            if (!w.getBlockState(n).isSolidBlock(w, n)) continue;
            Direction face = d.getOpposite();
            Vec3d hv = Vec3d.ofCenter(n).add(face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
            return new BlockHitResult(hv, face, n, false);
        }
        return null;
    }

    private int findGlow(ClientPlayerEntity p) {
        for (int i = 0; i < 9; i++) if (p.getInventory().getStack(i).isOf(Items.GLOWSTONE)) return i;
        return -1;
    }
}
