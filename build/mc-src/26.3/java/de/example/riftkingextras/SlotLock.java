package de.example.riftkingextras;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Locked hotbar slots: press the lock key (default L) to lock or unlock the selected slot; a locked slot cannot be
 * dropped with Q and shows a little padlock.
 */
public final class SlotLock {
    private SlotLock() {}

    private static KeyMapping key;

    static void init(KeyMapping.Category category) {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.riftkingextras.slot_lock", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.KEY_K, category));
    }

    public static boolean locked(int slot) {
        return slot >= 0 && slot < 9 && (MiscConfig.lockedSlots & (1 << slot)) != 0;
    }

    /** True when dropping from the selected slot must be stopped. */
    public static boolean blockDrop() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !locked(mc.player.getInventory().getSelectedSlot())) return false;
        ChatOut.send(Component.literal("§a[Melon] §7This slot is locked. Press " + key.getTranslatedKeyMessage().getString() + " to unlock it."));
        return true;
    }

    static void tick(Minecraft mc) {
        if (key == null || mc.player == null) return;
        while (key.consumeClick()) {
            int s = mc.player.getInventory().getSelectedSlot();
            MiscConfig.lockedSlots ^= 1 << s;
            MiscConfig.save();
            Titles.show("lock", locked(s) ? "Slot " + (s + 1) + " locked" : "Slot " + (s + 1) + " unlocked", locked(s) ? 0xFFFFAA00 : 0xFF55FF55, 1200, false);
        }
    }

    static void render(GuiGraphicsExtractor g) {
        if (MiscConfig.lockedSlots == 0 || Minecraft.getInstance().player == null) return;
        int w = g.guiWidth(), h = g.guiHeight();
        for (int i = 0; i < 9; i++) {
            if (!locked(i)) continue;
            int x = w / 2 - 91 + 3 + i * 20 + 11, y = h - 19 - 1;
            // padlock: shackle and body
            g.fill(x + 1, y, x + 4, y + 1, 0xFFE8C468);
            g.fill(x, y + 1, x + 1, y + 3, 0xFFE8C468);
            g.fill(x + 4, y + 1, x + 5, y + 3, 0xFFE8C468);
            g.fill(x - 1, y + 3, x + 6, y + 7, 0xFFE8C468);
            g.fill(x + 2, y + 4, x + 3, y + 6, 0xFF5E3B1A);
        }
    }
}
