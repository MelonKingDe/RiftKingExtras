package de.example.riftkingextras;

import de.example.riftkingextras.mixin.GuiGraphicsExtractorAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2f;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Draws the items of the stored (not opened) storage pages with item models that are worked out once and then kept.
 * Normally every item looks up its model again in every frame; with hundreds of items on screen that is most of the
 * lag. Clocks and compasses change all the time and are drawn the normal way; player heads are looked up again every
 * few seconds, because their skin may still be loading the first time. Same technique as the storage overlay of Skysoft.
 */
final class StorageItemCache {
    private record Entry(TrackingItemStackRenderState model, long createdMs) {}

    private static final long HEAD_REFRESH_MS = 3000;
    private static final Map<ItemStack, Entry> MODELS = new IdentityHashMap<>();
    private static boolean broken = false; // if the fast way fails once, the normal way is used from then on

    private StorageItemCache() {}

    private static boolean live(ItemStack stack) {
        return stack.is(Items.CLOCK) || stack.is(Items.COMPASS) || stack.is(Items.RECOVERY_COMPASS);
    }

    private static TrackingItemStackRenderState resolve(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        TrackingItemStackRenderState model = new TrackingItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(model, stack, ItemDisplayContext.GUI, mc.level, mc.player, 0);
        return model;
    }

    /** Draws a stored item (with its count) at x, y; scissor is the visible area of the pages. */
    static void draw(GuiGraphicsExtractor g, ItemStack stack, int x, int y, ScreenRectangle scissor) {
        if (stack.isEmpty()) return;
        if (broken || live(stack)) {
            g.item(stack, x, y);
        } else {
            try {
                long now = System.currentTimeMillis();
                Entry entry = MODELS.get(stack);
                boolean head = stack.is(Items.PLAYER_HEAD);
                if (entry == null || (head && now - entry.createdMs() > HEAD_REFRESH_MS)) {
                    entry = new Entry(resolve(stack), now);
                    MODELS.put(stack, entry);
                }
                GuiItemRenderState state = new GuiItemRenderState(new Matrix3x2f(g.pose()), entry.model(), x, y, scissor);
                ((GuiGraphicsExtractorAccessor) g).riftkingextras$getGuiRenderState().addItem(state);
            } catch (RuntimeException | LinkageError e) {
                broken = true;
                g.item(stack, x, y);
            }
        }
        g.itemDecorations(Minecraft.getInstance().font, stack, x, y);
    }

    /** Forgets all models (when the storage screen closes). */
    static void clear() {
        MODELS.clear();
    }
}
