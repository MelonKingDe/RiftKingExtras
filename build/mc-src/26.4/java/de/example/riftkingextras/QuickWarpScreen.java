package de.example.riftkingextras;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Quick warp wheel: press the key (default G) and click where you want to go; the warp command is sent for you only
 * when you click. Releasing the key over a destination works too.
 */
public class QuickWarpScreen extends Screen {
    static final String[][] WARPS = {{"Island", "is"}, {"Hub", "warp hub"}, {"Garden", "warp garden"}, {"Dungeon Hub", "warp dhub"},
            {"Crimson Isle", "warp crimson"}, {"Dwarven Mines", "warp mines"}, {"Crystal Hollows", "warp ch"}, {"The Park", "warp park"},
            {"The End", "warp end"}, {"Spider's Den", "warp spider"}, {"The Barn", "warp barn"}, {"Museum", "warp museum"}};
    private static KeyMapping key;
    private int hovered = -1;
    private final long opened = System.currentTimeMillis();

    public QuickWarpScreen() {
        super(Component.literal("Quick warp"));
    }

    static void init(KeyMapping.Category category) {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.riftkingextras.quick_warp", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.KEY_G, category));
    }

    static void tick(Minecraft mc) {
        if (key == null) return;
        while (key.consumeClick()) {
            if (MiscConfig.quickWarp && mc.player != null && mc.gui.screen() == null && SkyBlockState.onSkyBlock) mc.gui.setScreen(new QuickWarpScreen());
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int at(double mx, double my) {
        double dx = mx - this.width / 2.0, dy = my - this.height / 2.0;
        if (dx * dx + dy * dy < 30 * 30) return -1;
        double a = Math.atan2(dy, dx) + Math.PI / 2;
        if (a < 0) a += Math.PI * 2;
        return (int) Math.floor(a / (Math.PI * 2) * WARPS.length + 0.5) % WARPS.length;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
        g.fill(0, 0, this.width, this.height, 0x60000000);
        Font font = this.font;
        int cx = this.width / 2, cy = this.height / 2;
        int accent = Theme.accent();
        float k = Math.min(1f, (System.currentTimeMillis() - opened) / 150f);
        int r = Math.round(90 * (0.6f + 0.4f * k));
        hovered = at(mx, my);
        ClientSettingsScreen.fillRound(g, cx - 26, cy - 26, cx + 26, cy + 26, 26, 0xD00A0E0C);
        String mid = hovered >= 0 ? WARPS[hovered][0] : "Warp";
        g.text(font, font.plainSubstrByWidth(mid, 48), cx - Math.min(48, font.width(mid)) / 2, cy - 4, hovered >= 0 ? accent : 0xFFB8C0C6, false);
        for (int i = 0; i < WARPS.length; i++) {
            double a = i * Math.PI * 2 / WARPS.length - Math.PI / 2;
            int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
            String name = WARPS[i][0];
            int w = font.width(name) + 12;
            boolean on = i == hovered;
            ClientSettingsScreen.fillRound(g, x - w / 2, y - 9, x + w / 2, y + 9, 6, on ? RkeColors.withAlpha(accent, 0xC0) : 0xD00A0E0C);
            ClientSettingsScreen.outlineRound(g, x - w / 2, y - 9, x + w / 2, y + 9, 6, on ? 0xFFFFFFFF : RkeColors.withAlpha(accent, 0x90));
            g.text(font, name, x - font.width(name) / 2, y - 4, 0xFFFFFFFF, false);
        }
    }

    private void go(int i) {
        if (i < 0) return;
        var mc = Minecraft.getInstance();
        mc.gui.setScreen(null);
        if (mc.player != null) mc.player.connection.sendCommand(WARPS[i][1]);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int i = at(event.x(), event.y());
        if (i >= 0) {
            go(i);
            return true;
        }
        onClose();
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (key != null && key.matches(event) && hovered >= 0 && System.currentTimeMillis() - opened > 250) {
            go(hovered);
            return true;
        }
        return super.keyReleased(event);
    }
}
