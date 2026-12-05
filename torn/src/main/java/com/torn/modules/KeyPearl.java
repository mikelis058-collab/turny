package com.torn.modules;

import com.torn.Module;
import com.torn.Setting;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/** Press the keybind: swaps to a pearl, throws it where you are looking, swaps back. */
public class KeyPearl extends Module {
    private final Setting.Num delay = add(new Setting.Num("Throw Delay (ms)", 0, 300, 5, 0));
    private final Setting.Num cooldown = add(new Setting.Num("Cooldown (ms)", 0, 2000, 50, 1000));
    private final Setting.Bool swapBack = add(new Setting.Bool("Swap Back To Old Slot", true));

    private boolean pending;
    private long throwAt;
    private final Timer cd = new Timer();

    public KeyPearl() {
        super("Key Pearl", "Press the keybind to throw a pearl");
        addHumanize();
    }

    @Override public boolean isAction() { return true; }

    @Override
    public void onPress() {
        if (!cd.passed(cooldown.getInt())) return;
        if (skipRoll()) return;
        pending = true;
        throwAt = System.currentTimeMillis() + jittered(delay.get());
    }

    @Override
    public void onTick() {
        if (!pending || System.currentTimeMillis() < throwAt) return;
        pending = false;
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null || mc.currentScreen != null) return;

        int slot = -1;
        for (int i = 0; i < 9; i++) if (p.getInventory().getStack(i).isOf(Items.ENDER_PEARL)) { slot = i; break; }
        if (slot < 0) return;

        int prev = p.getInventory().getSelectedSlot();
        p.getInventory().setSelectedSlot(slot);
        mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
        p.swingHand(Hand.MAIN_HAND);
        if (swapBack.get() && slot != prev) p.getInventory().setSelectedSlot(prev);
        cd.reset();
    }
}
