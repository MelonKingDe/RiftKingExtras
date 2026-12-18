package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A tidier tab list on SkyBlock: Hypixel's tab widgets (Info, Skills, Stats, Commissions, ...) as separate cards in the
 * MelonClient look, arranged in columns; the player list can be left out.
 */
public final class TabHud {
    private TabHud() {}

    static boolean shouldReplace() {
        Minecraft mc = Minecraft.getInstance();
        return MiscConfig.tabHud && SkyBlockState.onSkyBlock && mc.getConnection() != null && mc.options.keyPlayerList.isDown();
    }

    private record Card(Component title, List<Component> lines) {}

    private static List<Card> cards(Minecraft mc) {
        List<PlayerInfo> infos = new ArrayList<>(mc.getConnection().getListedOnlinePlayers());
        infos.sort(Comparator.comparing(pi -> pi.getProfile().name()));
        List<Card> out = new ArrayList<>();
        Component title = null;
        List<Component> lines = new ArrayList<>();
        boolean skipping = false;
        for (PlayerInfo pi : infos) {
            Component dn = pi.getTabListDisplayName();
            if (dn == null) continue;
            String s = dn.getString().trim();
            if (s.isEmpty()) {
                if (title != null && !skipping && !lines.isEmpty()) out.add(new Card(title, lines));
                title = null;
                lines = new ArrayList<>();
                skipping = false;
                continue;
            }
            if (title == null) {
                title = dn;
                skipping = MiscConfig.tabHudHidePlayers && s.startsWith("Players (");
                continue;
            }
            lines.add(dn);
        }
        if (title != null && !skipping && !lines.isEmpty()) out.add(new Card(title, lines));
        return out;
    }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        List<Card> cards = cards(mc);
        if (cards.isEmpty()) return;
        int cw = 0;
        for (Card c : cards) {
            cw = Math.max(cw, font.width(c.title()));
            for (Component l : c.lines()) cw = Math.max(cw, font.width(l));
        }
        cw = Math.min(cw + 14, 190);
        int maxH = g.guiHeight() - 30;
        // fill columns top to bottom
        List<List<Card>> cols = new ArrayList<>();
        List<Card> col = new ArrayList<>();
        int h = 0;
        for (Card c : cards) {
            int ch = 16 + c.lines().size() * 10 + 6;
            if (!col.isEmpty() && h + ch > maxH) {
                cols.add(col);
                col = new ArrayList<>();
                h = 0;
            }
            col.add(c);
            h += ch;
        }
        if (!col.isEmpty()) cols.add(col);
        int totalW = cols.size() * (cw + 6) - 6;
        int x = Math.max(4, (g.guiWidth() - totalW) / 2);
        int accent = Theme.accent();
        for (List<Card> cl : cols) {
            int y = 12;
            for (Card c : cl) {
                int ch = 16 + c.lines().size() * 10;
                ClientSettingsScreen.fillRound(g, x, y, x + cw, y + ch, 5, 0xD00A0E0C);
                ClientSettingsScreen.outlineRound(g, x, y, x + cw, y + ch, 5, RkeColors.withAlpha(accent, 0x90));
                g.text(font, font.substrByWidth(c.title(), cw - 12).getString(Integer.MAX_VALUE), x + 7, y + 4, accent, false);
                g.fill(x + 6, y + 14, x + cw - 6, y + 15, 0x30FFFFFF);
                int ly = y + 17;
                g.enableScissor(x + 2, y, x + cw - 3, y + ch);
                for (Component l : c.lines()) {
                    g.text(font, l, x + 7, ly, 0xFFFFFFFF, false);
                    ly += 10;
                }
                g.disableScissor();
                y += ch + 6;
            }
            x += cw + 6;
        }
    }
}
