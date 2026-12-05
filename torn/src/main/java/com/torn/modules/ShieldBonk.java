package com.torn.modules;

import com.torn.Module;
import com.torn.Setting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

/**
 * After you hit a player, if they raise a shield, swaps to an axe, hits the shield,
 * and swaps back to your previous item.
 */
public class ShieldBonk extends Module {
    private final Setting.Num window = add(new Setting.Num("Time After Hit (ms)", 200, 3000, 50, 1500));
    private final Setting.Num reaction = add(new Setting.Num("Reaction (ms)", 0, 300, 5, 50));
    private final Setting.Num rehit = add(new Setting.Num("Re-hit Delay (ms)", 100, 1000, 25, 400));
    private final Setting.Bool onlyAfterHit = add(new Setting.Bool("Only After I Hit Them", true));
    private final Setting.Bool swapBack = add(new Setting.Bool("Swap Back To Old Slot", true));

    private int blockSeenId = -1;
    private long blockSeenAt, nextCd;
    private boolean prevAttack;
    private final Timer cd = new Timer();

    public ShieldBonk() {
        super("Shield Bonk", "Axes a shield right after you hit them");
        addHumanize();
    }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.currentScreen != null || mc.interactionManager == null) return;

        // remember who you manually hit
        boolean atk = mc.options.attackKey.isPressed();
        if (atk && !prevAttack && mc.crosshairTarget instanceof EntityHitResult r0) markAttack(r0.getEntity().getId());
        prevAttack = atk;

        if (!(mc.crosshairTarget instanceof EntityHitResult r) || !(r.getEntity() instanceof PlayerEntity t) || !t.isAlive()) {
            blockSeenId = -1;
            return;
        }
        if (!t.isBlocking()) { blockSeenId = -1; return; }

        long now = System.currentTimeMillis();
        if (t.getId() != blockSeenId) { blockSeenId = t.getId(); blockSeenAt = now + jittered(reaction.get()); }
        if (now < blockSeenAt) return;
        if (onlyAfterHit.get() && !(lastAttackId == t.getId() && now - lastAttackTime <= window.get())) return;
        if (!cd.passed(nextCd)) return;

        int axe = findAxe(p);
        if (axe < 0) return;
        cd.reset();
        nextCd = jittered(rehit.get());
        if (skipRoll()) return;

        int prev = p.getInventory().getSelectedSlot();
        if (axe != prev) p.getInventory().setSelectedSlot(axe);
        mc.interactionManager.attackEntity(p, t);
        p.swingHand(Hand.MAIN_HAND);
        if (swapBack.get() && axe != prev) p.getInventory().setSelectedSlot(prev);
        markAttack(t.getId());
    }

    private int findAxe(ClientPlayerEntity p) {
        for (int i = 0; i < 9; i++) {
            ItemStack s = p.getInventory().getStack(i);
            if (s.isIn(ItemTags.AXES)) return i;
        }
        return -1;
    }
}
