package com.torn.modules;

import com.torn.Module;
import com.torn.Setting;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

/** While your inventory is open, moves a totem into the offhand (and optionally a hotbar slot). */
public class AutoInvTotem extends Module {
    private final Setting.Num delay = add(new Setting.Num("Delay (ms)", 0, 500, 5, 80));
    private final Setting.Num hotbarSlot = add(new Setting.Num("Hotbar Slot (0=off)", 0, 9, 1, 0));
    private final Timer t = new Timer();
    private long next;

    public AutoInvTotem() {
        super("Auto Inv Totem", "Refills offhand totem while inventory is open");
        addHumanize();
    }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.interactionManager == null || !(mc.currentScreen instanceof InventoryScreen)) return;
        if (!t.passed(next)) return;
        PlayerInventory inv = p.getInventory();

        if (!p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            int i = findTotem(inv, true);
            if (i >= 0) { if (!skipRoll()) click(p, sid(i), 40); done(); return; }
        }
        int hs = hotbarSlot.getInt();
        if (hs > 0 && !inv.getStack(hs - 1).isOf(Items.TOTEM_OF_UNDYING)) {
            int i = findTotem(inv, false);
            if (i >= 0) { if (!skipRoll()) click(p, sid(i), hs - 1); done(); }
        }
    }

    private void done() { t.reset(); next = jittered(delay.get()); }

    private void click(ClientPlayerEntity p, int slot, int button) {
        mc.interactionManager.clickSlot(p.currentScreenHandler.syncId, slot, button, SlotActionType.SWAP, p);
    }

    /** Player inventory index -> slot id in the inventory screen. */
    private int sid(int i) { return i < 9 ? 36 + i : i; }

    private int findTotem(PlayerInventory inv, boolean includeHotbar) {
        for (int i = 9; i < 36; i++) if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return i;
        if (includeHotbar) for (int i = 0; i < 9; i++) if (inv.getStack(i).isOf(Items.TOTEM_OF_UNDYING)) return i;
        return -1;
    }
}
