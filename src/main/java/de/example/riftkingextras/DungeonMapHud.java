package de.example.riftkingextras;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.Arrays;

/**
 * Dungeon map: the map Hypixel gives you in hotbar slot 9 as a movable HUD, with the players on it (you in the accent
 * colour, others in white), so you see the dungeon without switching to the map.
 */
public final class DungeonMapHud {
    private DungeonMapHud() {}

    private static final Identifier ID = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "dungeon_map");
    private static DynamicTexture texture;
    private static MapId mapId = null;
    private static byte[] lastColors = null;
    private static boolean dirty = false;
    static final int SIZE = 128;

    private static MapItemSavedData data(Minecraft mc) {
        if (mc.player == null || mc.level == null) return null;
        ItemStack st = mc.player.getInventory().getItem(8);
        if (st.is(Items.FILLED_MAP) && st.has(DataComponents.MAP_ID)) mapId = st.get(DataComponents.MAP_ID);
        if (mapId == null) return null;
        return MapItem.getSavedData(mapId, mc.level);
    }

    private static void update(MapItemSavedData d) {
        if (texture == null) {
            texture = new DynamicTexture(() -> "MelonClient dungeon map", SIZE, SIZE, true);
            Minecraft.getInstance().getTextureManager().register(ID, texture);
        }
        if (lastColors != null && Arrays.equals(lastColors, d.colors)) return;
        lastColors = d.colors.clone();
        NativeImage px = texture.getPixels();
        if (px == null) return;
        for (int y = 0; y < SIZE; y++)
            for (int x = 0; x < SIZE; x++) px.setPixel(x, y, MapColor.getColorFromPackedId(d.colors[x + y * SIZE]));
        dirty = true;
    }

    static int scaledSize() {
        return (int) Math.ceil(SIZE * MiscConfig.dmapScale) + 8;
    }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!MiscConfig.dungeons || !MiscConfig.dungeonMap || mc.player == null || !DungeonScore.inDungeon()) {
            if (!DungeonScore.inDungeon()) {
                mapId = null;
                lastColors = null;
            }
            return;
        }
        if (HudEditScreen.previewing(mc, HudKind.DMAP)) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        draw(g, HudKind.DMAP.clampX(sw, MiscConfig.dmapX), HudKind.DMAP.clampY(sh, MiscConfig.dmapY));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        Minecraft mc = Minecraft.getInstance();
        int s = scaledSize();
        TrackerHud.rrect(g, x, y, x + s, y + s, 0xCC0E0E14);
        TrackerHud.border(g, x, y, x + s, y + s, RkeColors.withAlpha(Theme.accent(), 0x90));
        MapItemSavedData d = data(mc);
        if (d == null) {
            g.text(mc.font, "No map yet", x + 8, y + 8, TrackerHud.MUTED, false);
            return;
        }
        try {
            update(d);
            if (dirty) {
                texture.upload();
                dirty = false;
            }
        } catch (RuntimeException e) {
            return;
        }
        int inner = s - 8;
        g.blit(RenderPipelines.GUI_TEXTURED, ID, x + 4, y + 4, 0f, 0f, inner, inner, SIZE, SIZE, SIZE, SIZE);
        // players
        float k = inner / 256f;
        int accent = Theme.accent();
        for (MapDecoration dec : d.getDecorations()) {
            int px = x + 4 + Math.round((dec.x() + 128) * k), py = y + 4 + Math.round((dec.y() + 128) * k);
            String type = dec.type().getRegisteredName();
            int c = type.contains("frame") ? accent : 0xFFFFFFFF; // Hypixel marks you with the frame icon
            g.fill(px - 2, py - 2, px + 2, py + 2, 0xFF000000);
            g.fill(px - 1, py - 1, px + 1, py + 1, c);
        }
    }
}
