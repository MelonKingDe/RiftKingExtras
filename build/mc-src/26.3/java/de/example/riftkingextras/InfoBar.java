package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A small info HUD: your active pet (from the summon / Autopet messages), the Booster Cookie time left and the
 * active potion effects count (from the tab list), and the time of day in SkyBlock. Warns when the cookie runs out.
 */
public final class InfoBar {
    private InfoBar() {}

    private static final Pattern SUMMON = Pattern.compile("^(?:You summoned your|Autopet equipped your) (.+?)!(?: VIEW RULE)?$");
    private static final Pattern DESPAWN = Pattern.compile("^You despawned your .+!$");
    private static String pet = "";
    private static String cookie = "", effects = "";
    private static boolean cookieWarned = false;
    private static int ticks = 0;
    static final int W = 150;

    static void onChat(String raw) {
        if (raw == null) return;
        String t = raw.replaceAll("§.", "").trim();
        Matcher m = SUMMON.matcher(t);
        if (m.matches()) pet = m.group(1);
        else if (DESPAWN.matcher(t).matches()) pet = "";
    }

    static void tick(Minecraft mc) {
        if (!MiscConfig.infoBar || mc.player == null || mc.getConnection() == null || ++ticks % 40 != 0) return;
        String c = "", e = "";
        try {
            List<PlayerInfo> infos = new ArrayList<>(mc.getConnection().getListedOnlinePlayers());
            infos.sort(java.util.Comparator.comparing(pi -> pi.getProfile().name()));
            List<String> ordered = new ArrayList<>();
            for (PlayerInfo pi : infos) {
                Component dn = pi.getTabListDisplayName();
                if (dn != null) ordered.add(dn.getString().trim());
            }
            for (int i = 0; i < ordered.size(); i++) {
                String s = ordered.get(i);
                if (s.startsWith("Cookie Buff") && i + 1 < ordered.size()) c = ordered.get(i + 1);
                if (s.startsWith("Active Effects") && i + 1 < ordered.size()) e = ordered.get(i + 1);
                if (s.startsWith("Pet:") && i + 1 < ordered.size() && pet.isEmpty()) pet = ordered.get(i + 1);
            }
        } catch (RuntimeException ignored) {
        }
        cookie = c;
        effects = e;
        boolean out = cookie.toLowerCase(java.util.Locale.ROOT).contains("not active");
        if (out && !cookieWarned && SkyBlockState.onSkyBlock && MiscConfig.cookieWarning) {
            cookieWarned = true;
            Titles.show("cookie", "Booster Cookie ran out!", 0xFFFFAA00, 3500, true);
        }
        if (!out) cookieWarned = false;
    }

    private static List<String[]> rows() {
        List<String[]> r = new ArrayList<>();
        String date = SkyCalendar.date(System.currentTimeMillis());
        r.add(new String[]{"Date", date.substring(0, date.indexOf(", Year"))});
        r.add(new String[]{"Pet", pet.isEmpty() ? "-" : pet});
        Drops.Data dd = Drops.data();
        Drops.ItemStat last = null;
        for (Drops.ItemStat s : dd.items.values()) if (last == null || s.last > last.last) last = s;
        if (last != null && last.last > 0) r.add(new String[]{"Last drop", last.name + " (" + Drops.ago(System.currentTimeMillis() - last.last) + ")"});
        if (!cookie.isEmpty()) r.add(new String[]{"Cookie", cookie});
        if (!effects.isEmpty()) r.add(new String[]{"Effects", effects});
        return r;
    }

    static int height() {
        return TrackerHud.HEADER_H + rows().size() * 11 + 5;
    }

    static int scaledWidth() {
        return (int) Math.ceil(W * MiscConfig.infoScale);
    }

    static int scaledHeight() {
        return (int) Math.ceil(height() * MiscConfig.infoScale);
    }

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!MiscConfig.infoBar || mc.player == null || !SkyBlockState.onSkyBlock) return;
        if (HudEditScreen.previewing(mc, HudKind.INFO)) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        draw(g, HudKind.INFO.clampX(sw, MiscConfig.infoX), HudKind.INFO.clampY(sh, MiscConfig.infoY));
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        Font font = Minecraft.getInstance().font;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(MiscConfig.infoScale, MiscConfig.infoScale);
        int h = height();
        TrackerHud.rrect(g, 0, 0, W, h, 0xCC0E0E14);
        TrackerHud.border(g, 0, 0, W, h, 0x33FFFFFF);
        GlowBorder.decorate(g, 0, 0, W, h, "info");
        g.text(font, "INFO", 8, 4, Theme.accent(), false);
        TrackerHud.rect(g, 6, TrackerHud.HEADER_H - 2, W - 6, TrackerHud.HEADER_H - 1, 0x22FFFFFF);
        int ry = TrackerHud.HEADER_H + 2;
        for (String[] r : rows()) {
            g.text(font, r[0], 8, ry, TrackerHud.LIGHT, false);
            String v = font.plainSubstrByWidth(r[1], W - 16 - font.width(r[0]) - 6);
            TrackerHud.right(g, font, v, W - 8, ry, 0xFFFFFFFF);
            ry += 11;
        }
        pose.popMatrix();
    }
}
