package de.example.riftkingextras;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The item list next to open inventories (like NEU / Skysoft): every SkyBlock item on the right side of the screen,
 * a search bar at the bottom, pages with the mouse wheel or the arrows. Hover for prices, click to open the item
 * (recipe, price history). Tab jumps into the search bar, right click on it clears it. Ctrl + mouse wheel makes the
 * list narrower or wider (also in the settings).
 */
public final class ItemListOverlay {
    private ItemListOverlay() {}

    private static String query = "";
    private static int page = 0;
    private static List<DropPrices.ItemInfo> filtered = List.of();
    private static String filteredFor = null;
    private static int filteredSize = -1;
    private static final Map<String, ItemStack> ICONS = new HashMap<>();

    private record Area(int x0, int y0, int cols, int rows) {
        int perPage() {
            return cols * rows;
        }
    }

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!FunConfig.c.itemList || !(screen instanceof AbstractContainerScreen<?> cs) || !SkyBlockState.onSkyBlock) return;
            AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
            int left = acc.riftkingextras$leftPos() + acc.riftkingextras$imageWidth() + 8;
            int right = w - 6;
            if (right - left < 18 * 4) return; // no room next to this menu
            Area a0 = area(cs, acc, w, h);
            EditBox box = new EditBox(client.font, a0.x0() - 2, h - 20, right - a0.x0() + 2, 14, Component.literal("Search items"));
            box.setHint(Component.literal("Search items...").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            box.setMaxLength(60);
            box.setValue(query);
            box.setResponder(v -> {
                query = v;
                page = 0;
            });
            Screens.getWidgets(screen).add(box);
            ScreenKeyboardEvents.allowKeyPress(screen).register((scr, key) -> {
                if (key.key() == 258 && FunConfig.c.itemListTab && !box.isFocused()) { // Tab
                    box.setFocused(true);
                    scr.setFocused(box);
                    return false;
                }
                if (box.isFocused() && (key.key() == 257 || key.key() == 335)) { // Enter: put the result into the box
                    Double r = calcResult(box.getValue());
                    if (r != null) box.setValue(plain(r));
                    return false;
                }
                if (box.isFocused() && key.key() != 256) {
                    box.keyPressed(key); // backspace, arrows, Enter; letters arrive as typed characters
                    return false;
                }
                return true;
            });
            ScreenMouseEvents.allowMouseClick(screen).register((scr, event) -> {
                if (event.button() == 1 && inside(box, event.x(), event.y())) {
                    box.setValue("");
                    return false;
                }
                Area a = area(cs, acc, w, h);
                int[] cell = cell(a, event.x(), event.y());
                if (cell[0] == -2) { // arrows
                    page = Math.max(0, page + cell[1]);
                    return false;
                }
                if (cell[0] >= 0) {
                    List<DropPrices.ItemInfo> list = list();
                    int idx = page * a.perPage() + cell[0];
                    if (idx < list.size()) {
                        DropPrices.ItemInfo it = list.get(idx);
                        Minecraft.getInstance().execute(() -> Minecraft.getInstance().gui.setScreen(new ItemListScreen(scr, it.name())));
                    }
                    return false;
                }
                // clicks on the empty part of the list must not count as "outside the menu" (that drops the held item)
                return !(event.x() >= a.x0() - 4 && event.y() >= 2 && event.y() < h - 24);
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((scr, mx, my, hs, vs) -> {
                Area a = area(cs, acc, w, h);
                if (mx < a.x0() || my > h - 22) return true;
                if (Minecraft.getInstance().hasControlDown()) { // Ctrl + scroll: narrower / wider
                    int avail = Math.max(1, (w - 6 - (acc.riftkingextras$leftPos() + acc.riftkingextras$imageWidth() + 8)) / 18);
                    int cur = FunConfig.c.itemListCols > 0 ? Math.min(FunConfig.c.itemListCols, avail) : avail;
                    cur = Math.max(2, Math.min(avail, cur + (vs > 0 ? 1 : -1)));
                    FunConfig.c.itemListCols = cur >= avail ? 0 : cur;
                    FunConfig.save();
                    Area n = area(cs, acc, w, h);
                    box.setX(n.x0() - 2);
                    box.setWidth(w - 6 - n.x0() + 2);
                    return false;
                }
                page = Math.max(0, page - (int) Math.signum(vs));
                return false;
            });
            ScreenEvents.remove(screen).register(scr -> {
                if (active == scr) active = null;
            });
            active = cs;
        });
    }

    /** The container screen the list is shown on right now (null = none). */
    private static AbstractContainerScreen<?> active;

    /**
     * Called by ScreenTooltipLayerMixin right before the screen draws its tooltips, so the list sits under the item
     * lore of the menu and our own tooltip is drawn in the same frame.
     */
    public static void beforeTooltips(net.minecraft.client.gui.screens.Screen screen, GuiGraphicsExtractor g, int mx, int my) {
        if (screen != active || !(screen instanceof AbstractContainerScreen<?> cs) || !FunConfig.c.itemList || !SkyBlockState.onSkyBlock) return;
        try {
            g.nextStratum();
            draw(cs, (AbstractContainerScreenAccessor) cs, g, mx, my, screen.width, screen.height);
        } catch (RuntimeException ignored) {
        }
    }

    private static boolean inside(EditBox b, double x, double y) {
        return x >= b.getX() && x < b.getX() + b.getWidth() && y >= b.getY() && y < b.getY() + b.getHeight();
    }

    private static Area area(AbstractContainerScreen<?> cs, AbstractContainerScreenAccessor acc, int w, int h) {
        int left = acc.riftkingextras$leftPos() + acc.riftkingextras$imageWidth() + 8;
        int right = w - 6;
        int cols = Math.max(1, (right - left) / 18);
        if (FunConfig.c.itemListCols > 0) cols = Math.max(2, Math.min(cols, FunConfig.c.itemListCols));
        int top = 22;
        int rows = Math.max(1, (h - 26 - (calcResult(query) != null ? 16 : 0) - top) / 18);
        int x0 = right - cols * 18;
        return new Area(x0, top, cols, rows);
    }

    /** {index on the page, 0} for an item, {-2, -1/+1} for the page arrows, {-1, 0} for nothing. */
    private static int[] cell(Area a, double mx, double my) {
        if (my >= 6 && my < 18) {
            int right = a.x0() + a.cols() * 18;
            if (mx >= a.x0() && mx < a.x0() + 14) return new int[]{-2, -1};
            if (mx >= right - 14 && mx < right) return new int[]{-2, 1};
        }
        if (mx < a.x0() || my < a.y0()) return new int[]{-1, 0};
        int c = (int) ((mx - a.x0()) / 18), r = (int) ((my - a.y0()) / 18);
        if (c >= a.cols() || r >= a.rows()) return new int[]{-1, 0};
        return new int[]{r * a.cols() + c, 0};
    }

    /** The search text as a calculation (3.5m*4, (2b-750m)/3, 15%*8m), or null if it is no calculation. */
    private static String calcFor = null;
    private static Double calcValue = null;

    static Double calcResult(String q) {
        if (q != null && q.equals(calcFor)) return calcValue;
        calcFor = q;
        calcValue = calcNow(q);
        return calcValue;
    }

    private static Double calcNow(String q) {
        String t = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        if (t.isEmpty() || !t.matches("[0-9.,kmbt%+\\-*/x^() ]+") || !t.matches(".*[0-9].*")) return null;
        if (!t.matches(".*([+\\-*/x^%(]|[0-9][kmbt]).*")) return null; // a plain number is no calculation
        try {
            double v = Extras.calc(t);
            return Double.isFinite(v) ? v : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    static String plain(double v) {
        return v == Math.floor(v) && Math.abs(v) < 1e15 ? String.format(Locale.ROOT, "%d", (long) v)
                : String.format(Locale.ROOT, "%.4f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static List<DropPrices.ItemInfo> list() {
        String q = calcResult(query) != null ? "" : query; // while calculating, show every item
        List<DropPrices.ItemInfo> all = DropPrices.items();
        if (q.equals(filteredFor) && all.size() == filteredSize) return filtered;
        String[] words = q.toLowerCase(Locale.ROOT).trim().split("\\s+");
        List<DropPrices.ItemInfo> out = new ArrayList<>();
        for (DropPrices.ItemInfo i : all) {
            String n = i.name().toLowerCase(Locale.ROOT), id = i.id().toLowerCase(Locale.ROOT);
            boolean ok = true;
            for (String wd : words) if (!wd.isEmpty() && !n.contains(wd) && !id.contains(wd)) { ok = false; break; }
            if (ok) out.add(i);
        }
        out.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
        filtered = out;
        filteredFor = q;
        filteredSize = all.size();
        return out;
    }

    private static int iconsVersion = -1;

    static ItemStack icon(DropPrices.ItemInfo info) {
        if (iconsVersion != ItemTextures.version) {
            ICONS.clear();
            iconsVersion = ItemTextures.version;
        }
        return ICONS.computeIfAbsent(info.id(), k -> {
            ItemStack st = ItemListScreen.icon(info.material());
            String skin = info.skin();
            if (skin != null && !skin.isEmpty()) {
                try {
                    String value = skin;
                    if (skin.trim().startsWith("{")) { // {"value": "...", "signature": "..."}
                        com.google.gson.JsonObject o = com.google.gson.JsonParser.parseString(skin).getAsJsonObject();
                        value = o.has("value") ? o.get("value").getAsString() : skin;
                    }
                    st = new ItemStack(Items.PLAYER_HEAD);
                    GameProfile gp = new GameProfile(UUID.nameUUIDFromBytes(value.getBytes()), "item",
                            new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", value))));
                    st.set(DataComponents.PROFILE, ResolvableProfile.createResolved(gp));
                } catch (Throwable ignored) {
                }
            }
            return ItemTextures.dress(st, info.id(), null, info.name());
        });
    }

    private static int tierColor(String tier) {
        return switch (tier == null ? "" : tier) {
            case "UNCOMMON" -> 0xFF55FF55;
            case "RARE" -> 0xFF5555FF;
            case "EPIC" -> 0xFFAA00AA;
            case "LEGENDARY" -> 0xFFFFAA00;
            case "MYTHIC" -> 0xFFFF55FF;
            case "DIVINE" -> 0xFF55FFFF;
            case "SPECIAL", "VERY_SPECIAL" -> 0xFFFF5555;
            default -> 0xFFFFFFFF;
        };
    }

    private static void draw(AbstractContainerScreen<?> cs, AbstractContainerScreenAccessor acc, GuiGraphicsExtractor g, int mx, int my, int w, int h) {
        Font font = Minecraft.getInstance().font;
        Area a = area(cs, acc, w, h);
        List<DropPrices.ItemInfo> list = list();
        int per = a.perPage();
        int pages = Math.max(1, (list.size() + per - 1) / per);
        if (page >= pages) page = pages - 1;
        int right = a.x0() + a.cols() * 18;
        ClientSettingsScreen.fillRound(g, a.x0() - 4, 2, right + 3, h - 24, 6, 0x90060A0C);
        ClientSettingsScreen.outlineRound(g, a.x0() - 4, 2, right + 3, h - 24, 6, RkeColors.withAlpha(Theme.accent(), 0x70));
        // page bar
        String p = (page + 1) + " / " + pages;
        g.text(font, p, (a.x0() + right) / 2 - font.width(p) / 2, 8, 0xFFE0E0E0, false);
        g.text(font, "<", a.x0() + 3, 8, page > 0 ? Theme.accent() : 0xFF505050, false);
        g.text(font, ">", right - 8, 8, page < pages - 1 ? Theme.accent() : 0xFF505050, false);
        Double calc = calcResult(query);
        if (calc != null) {
            String nice = Math.abs(calc) >= 1000 ? (calc == Math.floor(calc) && Math.abs(calc) < 1e15 ? String.format(Locale.ROOT, "%,d", calc.longValue())
                    : String.format(Locale.ROOT, "%,.2f", calc)) : plain(calc);
            String shortV = Math.abs(calc) >= 1e4 ? "  \u00a78(" + ProfileViewerScreen.big(calc) + ")" : "";
            String line = "= " + nice;
            int bx0 = a.x0() - 2, by1 = h - 22, by0 = by1 - 14;
            ClientSettingsScreen.fillRound(g, bx0, by0, right + 1, by1, 3, 0xE0101519);
            ClientSettingsScreen.outlineRound(g, bx0, by0, right + 1, by1, 3, RkeColors.withAlpha(Theme.accent(), 0xB0));
            String shown = font.plainSubstrByWidth(line + shortV, right - bx0 - 8);
            g.text(font, shown, bx0 + 4, by0 + 3, 0xFFFFFFFF, false);
            if (mx >= bx0 && mx < right && my >= by0 && my < by1)
                g.setComponentTooltipForNextFrame(font, List.of(Component.literal("\u00a7aCalculator"), Component.literal("\u00a77" + query.trim() + " = \u00a7f" + nice),
                        Component.literal("\u00a78Enter puts the result into the search bar"), Component.literal("\u00a78k, m, b, t, %, + - * / ^ and brackets")), mx, my);
        }
        if (list.isEmpty()) {
            String s = DropPrices.items().isEmpty() ? "Loading items..." : "Nothing found";
            g.text(font, s, (a.x0() + right) / 2 - font.width(s) / 2, a.y0() + 8, 0xFF8A949B, false);
            return;
        }
        DropPrices.ItemInfo hovered = null;
        for (int i = 0; i < per; i++) {
            int idx = page * per + i;
            if (idx >= list.size()) break;
            DropPrices.ItemInfo it = list.get(idx);
            int x = a.x0() + (i % a.cols()) * 18, y = a.y0() + (i / a.cols()) * 18;
            boolean hv = mx >= x && mx < x + 18 && my >= y && my < y + 18;
            if (FunConfig.c.itemListSlots) g.fill(x + 1, y + 1, x + 17, y + 17, hv ? 0x50FFFFFF : 0x22000000);
            else if (hv) g.fill(x + 1, y + 1, x + 17, y + 17, 0x50FFFFFF);
            g.item(icon(it), x + 1, y + 1);
            if (hv) hovered = it;
        }
        if (hovered != null) {
            List<Component> tip = new ArrayList<>();
            ItemListScreen.requestRecipe(hovered.id());
            com.google.gson.JsonObject neu = ItemListScreen.RECIPES.get(hovered.id());
            String display = neu != null && neu.has("displayname") ? neu.get("displayname").getAsString() : null;
            if (display != null && !display.isBlank()) tip.add(Component.literal(display));
            else tip.add(Component.literal(hovered.name()).withColor(tierColor(hovered.tier()) & 0xFFFFFF));
            if (neu != null && neu.has("lore") && neu.get("lore").isJsonArray()) {
                for (com.google.gson.JsonElement l : neu.getAsJsonArray("lore")) tip.add(Component.literal(l.getAsString()));
            } else {
                if (hovered.tier() != null && !hovered.tier().isEmpty()) tip.add(Component.literal("§8" + hovered.tier().replace('_', ' ')));
                tip.add(Component.literal("§8Loading lore..."));
            }
            double bin = DropPrices.bin(hovered.id()), bzBuy = DropPrices.bazaarBuyById(hovered.id()), bzSell = DropPrices.bazaarSell(hovered.id()), npc = DropPrices.npc(hovered.id());
            if (bin > 0 || bzBuy > 0 || bzSell > 0 || npc > 0) tip.add(Component.literal(""));
            if (bin > 0) tip.add(Component.literal("§7Lowest BIN: §6" + TrackerHud.fmt(Math.round(bin))));
            if (bzBuy > 0) tip.add(Component.literal("§7Bazaar buy: §6" + TrackerHud.fmt(Math.round(bzBuy))));
            if (bzSell > 0) tip.add(Component.literal("§7Bazaar sell: §6" + TrackerHud.fmt(Math.round(bzSell))));
            if (npc > 0) tip.add(Component.literal("§7NPC sell: §6" + TrackerHud.fmt(Math.round(npc))));
            tip.add(Component.literal("§8" + hovered.id()));
            tip.add(Component.literal("§aClick for recipe and price history"));
            g.setComponentTooltipForNextFrame(font, tip, mx, my);
        }
    }
}
