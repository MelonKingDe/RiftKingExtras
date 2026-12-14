package de.example.riftkingextras;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * The wardrobe (/mc wardrobe, /mc capes): all cosmetics as pictures in tabs (capes, wings, auras, hats, orbiting
 * things, balloons, footprints), a big preview, click one to wear it.
 */
public class WardrobeScreen extends Screen {
    private final Screen parent;
    private float scroll = 0;
    private int tab = 0;
    private int capeFilter = -1; // capes: -1 all, -2 classic, else a style
    private int hover = -1, hoverWas = -1;
    private long hoverSince = 0;
    private boolean favOnly = false;
    private EditBox search;
    private static final int OUTFITS = 5;

    /** One tab: its name, all entries (classic first), the HD designs, how to read and set the worn one. */
    private record Tab(String name, String[] names, int classic, CosmeticArt.Design[] hd, IntSupplier get, IntConsumer set, int tw, int th) {}

    private static final Tab[] TABS = {
            new Tab("Capes", Capes.NAMES, Capes.HD, null, () -> MiscConfig.cape, v -> { MiscConfig.cape = v; MiscConfig.save(); }, 80, 128),
            new Tab("Wings", Wearables.WINGS, Wearables.WINGS_CLASSIC.length, CosmeticArt.WINGS, () -> FunConfig.c.wings, v -> { FunConfig.c.wings = v; FunConfig.save(); }, 192, 96),
            new Tab("Auras", Wearables.AURAS, Wearables.AURAS_CLASSIC.length, CosmeticArt.AURAS, () -> FunConfig.c.aura, v -> { FunConfig.c.aura = v; FunConfig.save(); }, 96, 96),
            new Tab("Hats", Wearables.HATS, Wearables.HATS_CLASSIC.length, CosmeticArt.HATS, () -> FunConfig.c.hat, v -> { FunConfig.c.hat = v; FunConfig.save(); }, 96, 96),
            new Tab("Orbit", Wearables.ORBITS, Wearables.ORBITS_CLASSIC.length, CosmeticArt.ORBITS, () -> FunConfig.c.orbit, v -> { FunConfig.c.orbit = v; FunConfig.save(); }, 96, 96),
            new Tab("Balloons", Wearables.BALLOONS, Wearables.BALLOONS_CLASSIC.length, CosmeticArt.BALLOONS, () -> FunConfig.c.balloon, v -> { FunConfig.c.balloon = v; FunConfig.save(); }, 64, 96),
            new Tab("Footprints", Wearables.PRINTS, Wearables.PRINTS_CLASSIC.length, CosmeticArt.PRINTS, () -> FunConfig.c.footprintColor, v -> {
                FunConfig.c.footprintColor = v;
                FunConfig.c.footprints = true;
                FunConfig.save();
            }, 48, 96),
            new Tab("Kill effects", KillEffects.NAMES, KillEffects.CLASSIC.length, CosmeticArt.ORBITS, () -> MiscConfig.killEffect, v -> { MiscConfig.killEffect = v; MiscConfig.save(); }, 96, 96),
            new Tab("Trails", Trails.NAMES, Trails.CLASSIC.length, CosmeticArt.ORBITS, () -> MiscConfig.trail, v -> { MiscConfig.trail = v; MiscConfig.save(); }, 96, 96),
            new Tab("Pets", Wearables.PETS, Wearables.PETS_CLASSIC.length, CosmeticArt.PETS, () -> FunConfig.c.pet, v -> { FunConfig.c.pet = v; FunConfig.save(); }, 96, 96),
            new Tab("Back", Wearables.BACKS, Wearables.BACKS_CLASSIC.length, CosmeticArt.BACKS, () -> FunConfig.c.back, v -> { FunConfig.c.back = v; FunConfig.save(); }, 48, 96),
            new Tab("Above head", Wearables.OVERHEADS, Wearables.OVERHEADS_CLASSIC.length, CosmeticArt.OVERHEADS, () -> FunConfig.c.overhead, v -> { FunConfig.c.overhead = v; FunConfig.save(); }, 128, 96),
    };

    private static final Identifier[] ATLAS = new Identifier[TABS.length];
    private static final int[] ATLAS_W = new int[TABS.length], ATLAS_H = new int[TABS.length];
    private static final boolean[] ATLAS_READY = new boolean[TABS.length], ATLAS_WORKING = new boolean[TABS.length];
    private static final int ACOLS = 10;

    public WardrobeScreen(Screen parent) {
        this(parent, 0);
    }

    public WardrobeScreen(Screen parent, int tab) {
        super(Component.literal("Wardrobe"));
        this.parent = parent;
        this.tab = tab;
        if (Capes.hd(MiscConfig.cape)) Capes.request(MiscConfig.cape);
        buildAtlas(tab);
    }

    @Override
    protected void init() {
        int[] L = layout();
        search = new EditBox(this.font, L[0] + 12, L[1] + L[3] - 20, L[4] - 24, 14, Component.literal("Search"));
        search.setHint(Component.literal("Search"));
        search.setMaxLength(32);
        search.setResponder(s -> scroll = 0);
        addRenderableWidget(search);
    }

    private static String favKey(int tab, int i) {
        return TABS[tab].name + ":" + TABS[tab].names[i];
    }

    private static boolean fav(int tab, int i) {
        return FunConfig.c.wardrobeFavs.contains(favKey(tab, i));
    }

    /** All worn cosmetics as one line: cape, wings, aura, hat, orbit, balloon, footprints. */
    private static String outfitNow() {
        StringBuilder b = new StringBuilder();
        for (int t = 0; t < TABS.length; t++) b.append(t == 0 ? "" : ",").append(TABS[t].names[Math.max(0, Math.min(TABS[t].names.length - 1, TABS[t].get.getAsInt()))]);
        return b.toString();
    }

    static void wearOutfit(String line) {
        String[] parts = line.split(",", -1);
        for (int t = 0; t < TABS.length && t < parts.length; t++) {
            int idx = java.util.Arrays.asList(TABS[t].names).indexOf(parts[t]); // saved by name, so new cosmetics never shift it
            if (idx >= 0) {
                TABS[t].set.accept(idx);
                if (t == 0 && Capes.hd(idx)) Capes.request(idx);
            }
        }
    }

    /** /mc outfit <n>: wear a saved outfit; returns the chat answer. */
    static String wearSlot(int n) {
        if (n < 1 || n > OUTFITS) return "Outfits are numbered 1 to " + OUTFITS;
        String o = outfit(n - 1);
        if (o.isEmpty()) return "Outfit " + n + " is empty: open /mc wardrobe and shift-click " + n + " to save what you wear";
        wearOutfit(o);
        return "Wearing outfit " + n;
    }

    /** /mc outfit share: the line for users.txt, copied to the clipboard, so other MelonClient players can see your HD cosmetics. */
    static String share() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return "Join a world first";
        String line = mc.player.getName().getString() + " | " + outfitNow();
        try {
            mc.keyboardHandler.setClipboard(line);
        } catch (Throwable ignored) {
        }
        return "Copied your outfit line. Send it to MelonKingDe to add it to users.txt; then other MelonClient players see your cape, wings, aura, hat, orbit, back item, pet and what floats above your head";
    }

    /** Wears a random HD cosmetic of every kind (footprints and kill effects stay as they are). */
    static void randomOutfit(java.util.Random rnd) {
        for (int t = 0; t < TABS.length; t++) {
            if (t == 6 || t == 7) continue;
            Tab tb = TABS[t];
            int i = tb.classic + rnd.nextInt(tb.names.length - tb.classic);
            tb.set.accept(i);
            if (t == 0) Capes.request(i);
        }
    }

    /** Daily outfit: the first time you play on a day, you get a new random outfit (the same one all day). */
    static void dailyCheck() {
        if (!FunConfig.c.dailyOutfit) return;
        String today = java.time.LocalDate.now().toString();
        if (today.equals(FunConfig.c.dailyOutfitDay)) return;
        FunConfig.c.dailyOutfitDay = today;
        randomOutfit(new java.util.Random(today.hashCode()));
        FunConfig.save();
        try {
            ChatOut.send(Component.literal("\u00A7a[Melon] \u00A77Your outfit of the day is on. Open /mc wardrobe to see it"));
        } catch (Throwable ignored) {
        }
    }

    static String outfit(int slot) {
        java.util.List<String> o = FunConfig.c.outfits;
        return slot < o.size() ? o.get(slot) : "";
    }

    private static void saveOutfit(int slot, String line) {
        java.util.List<String> o = FunConfig.c.outfits;
        while (o.size() <= slot) o.add("");
        o.set(slot, line);
        FunConfig.save();
    }

    private static boolean shiftDown() {
        try {
            long win = Minecraft.getInstance().getWindow().handle();
            return org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS
                    || org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        } catch (Throwable e) {
            return false;
        }
    }

    /** The outfit buttons and the random buttons under the preview: {x, y, w, slot} (slot -1 = random, -2 = random outfit). */
    private int[][] outfitButtons() {
        int[] L = layout();
        int x0 = L[0] + 12, w = L[4] - 24, y = L[1] + L[3] - 40;
        int bw = (w - 4 * (OUTFITS + 1)) / (OUTFITS + 2);
        int[][] out = new int[OUTFITS + 2][];
        for (int i = 0; i < OUTFITS; i++) out[i] = new int[]{x0 + i * (bw + 4), y, bw, i};
        int rx = x0 + OUTFITS * (bw + 4);
        out[OUTFITS] = new int[]{rx, y, x0 + w - rx, -1};
        out[OUTFITS + 1] = new int[]{x0, y - 17, w, -2};
        return out;
    }

    static WardrobeScreen tab(Screen parent, int tab) {
        return new WardrobeScreen(parent, tab);
    }

    private static int count(int t) {
        return t == 0 ? CapeArt.ALL.length : TABS[t].hd.length;
    }

    /** A small picture of one HD entry (wings as a pair, hats fitted into the square). */
    private static int[] thumb(int t, int k, int w, int h) {
        if (t == 0) return CapeArt.face(CapeArt.ALL[k], w, h);
        CosmeticArt.Design d = TABS[t].hd[k];
        int[] out = new int[w * h];
        if (t == 1) { // wings as a pair, the left one mirrored
            int hw = w / 2;
            int[] one = CosmeticArt.image(d, hw, h);
            for (int y = 0; y < h; y++)
                for (int x = 0; x < hw; x++) {
                    int c = one[y * hw + x];
                    out[y * w + hw + x] = c;
                    out[y * w + hw - 1 - x] = c;
                }
            return out;
        }
        if (d.kind() == CosmeticArt.Kind.HAT && d.mount() == CosmeticArt.EARS) { // two ears side by side
            int ew = w / 3, eh = h * 2 / 3;
            int[] ear = CosmeticArt.image(d, ew, eh);
            int y0 = (h - eh) / 2;
            for (int y = 0; y < eh; y++)
                for (int x = 0; x < ew; x++) {
                    int c = ear[y * ew + x];
                    out[(y0 + y) * w + w / 2 + ew / 6 + x] = c;
                    out[(y0 + y) * w + w / 2 - ew / 6 - 1 - x] = c;
                }
            return out;
        }
        if (d.kind() == CosmeticArt.Kind.HAT && d.mount() == CosmeticArt.BAND) {
            int bh = w / 4;
            int[] band = CosmeticArt.image(d, w, bh);
            int y0 = (h - bh) / 2;
            System.arraycopy(band, 0, out, y0 * w, band.length);
            return out;
        }
        return CosmeticArt.image(d, w, h);
    }

    private static void buildAtlas(int t) {
        if (ATLAS_READY[t] || ATLAS_WORKING[t]) return;
        ATLAS_WORKING[t] = true;
        Tab tb = TABS[t];
        int tw = tb.tw, th = tb.th, n = count(t);
        Thread th2 = new Thread(() -> {
            try {
                int rows = (n + ACOLS - 1) / ACOLS;
                int w = ACOLS * tw, h = rows * th;
                int[] px = new int[w * h];
                for (int i = 0; i < n; i++) {
                    int[] f = thumb(t, i, tw, th);
                    int ox = (i % ACOLS) * tw, oy = (i / ACOLS) * th;
                    for (int y = 0; y < th; y++) System.arraycopy(f, y * tw, px, (oy + y) * w + ox, tw);
                }
                Minecraft.getInstance().execute(() -> {
                    NativeImage img = new NativeImage(w, h, false);
                    for (int y = 0; y < h; y++)
                        for (int x = 0; x < w; x++) img.setPixel(x, y, px[y * w + x]);
                    Identifier id = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "wardrobe_" + t);
                    Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "MelonClient wardrobe " + t, img));
                    ATLAS[t] = id;
                    ATLAS_W[t] = w;
                    ATLAS_H[t] = h;
                    ATLAS_READY[t] = true;
                    ATLAS_WORKING[t] = false;
                });
            } catch (Throwable e) {
                ATLAS_WORKING[t] = false;
            }
        }, "MelonClient wardrobe previews");
        th2.setDaemon(true);
        th2.start();
    }

    private int[] shown() {
        Tab tb = TABS[tab];
        int n = tb.names.length, k = 0;
        int[] out = new int[n];
        for (int i = 0; i < n; i++) {
            if (tab == 0) {
                if (capeFilter == -2 && Capes.hd(i)) continue;
                if (capeFilter >= 0 && (!Capes.hd(i) || CapeArt.ALL[i - Capes.HD].style() != capeFilter)) continue;
            }
            if (favOnly && !fav(tab, i)) continue;
            String q = search == null ? "" : search.getValue().trim().toLowerCase(java.util.Locale.ROOT);
            if (!q.isEmpty() && !tb.names[i].toLowerCase(java.util.Locale.ROOT).contains(q)) continue;
            out[k++] = i;
        }
        return java.util.Arrays.copyOf(out, k);
    }

    /** Draws entry i of the tab into the box. */
    private void picture(GuiGraphicsExtractor g, int i, int x, int y, int w, int h, boolean big) {
        Tab tb = TABS[tab];
        if (i <= 0) {
            g.fill(x, y, x + w, y + h, 0xFF15191A);
            String s = "Off";
            g.text(this.font, s, x + w / 2 - this.font.width(s) / 2, y + h / 2 - 4, 0xFF8A949B, false);
            return;
        }
        if (tab == 0 && !Capes.hd(i)) {
            g.blit(RenderPipelines.GUI_TEXTURED, Capes.classicTexture(i), x, y, 1f, 1f, w, h, 10, 16, 64, 32);
            return;
        }
        if (i < tb.classic) { // the classic ones are drawn from blocks in the world, so here just their name
            g.fill(x, y, x + w, y + h, 0xFF15191A);
            String s = tb.names[i];
            int lines = 0;
            for (String part : s.split(" ")) {
                String p = this.font.plainSubstrByWidth(part, w - 2);
                g.text(this.font, p, x + w / 2 - this.font.width(p) / 2, y + 4 + lines * 9, 0xFFB8C0C6, false);
                lines++;
                if (4 + lines * 9 > h - 9) break;
            }
            return;
        }
        int k = i - tb.classic;
        if (tab == 0 && big && Capes.ready(i)) {
            int s = Capes.HD_SCALE;
            g.blit(RenderPipelines.GUI_TEXTURED, Capes.hdTexture(i), x, y, s, s, w, h, 10 * s, 16 * s, 64 * s, 32 * s);
        } else if (ATLAS_READY[tab]) {
            g.blit(RenderPipelines.GUI_TEXTURED, ATLAS[tab], x, y, (k % ACOLS) * tb.tw, (k / ACOLS) * tb.th, w, h, tb.tw, tb.th, ATLAS_W[tab], ATLAS_H[tab]);
        } else {
            g.fill(x, y, x + w, y + h, 0xFF15191A);
        }
    }

    private int[] layout() {
        int px = 12, py = 12, pw = this.width - 24, ph = this.height - 24;
        int left = Math.min(170, pw / 3);
        return new int[]{px, py, pw, ph, left};
    }

    /** Chips along the top: the tabs, and for capes the style filter. Returns {x, y, w, value} rows. */
    private java.util.List<int[]> chips(int gx, int gw, int y0) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        int cx = gx, cy = y0;
        for (int t = 0; t < TABS.length; t++) {
            int w = this.font.width(TABS[t].name) + 12;
            if (cx + w > gx + gw) {
                cx = gx;
                cy += 16;
            }
            out.add(new int[]{cx, cy, w, 1000 + t});
            cx += w + 4;
        }
        int fw = this.font.width("\u2764 Favorites") + 12;
        if (cx + fw > gx + gw) {
            cx = gx;
            cy += 17;
        }
        out.add(new int[]{cx, cy, fw, 2000});
        if (tab == 0) {
            cx = gx;
            cy += 17;
            int total = CapeArt.STYLE_NAMES.length + 2;
            for (int k = 0; k < total; k++) {
                int fv = k == 0 ? -1 : k == 1 ? -2 : k - 2;
                String label = chipLabel(fv);
                int w = this.font.width(label) + 10;
                if (cx + w > gx + gw) {
                    cx = gx;
                    cy += 15;
                }
                out.add(new int[]{cx, cy, w, fv});
                cx += w + 4;
            }
        }
        return out;
    }

    private static String chipLabel(int v) {
        if (v == 2000) return "\u2764 Favorites";
        if (v >= 1000) return TABS[v - 1000].name;
        return v == -1 ? "All" : v == -2 ? "Classic" : CapeArt.STYLE_NAMES[v];
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractBackground(g, mx, my, delta);
        int[] L = layout();
        int px = L[0], py = L[1], pw = L[2], ph = L[3], left = L[4];
        int accent = Theme.accent();
        Tab tb = TABS[tab];
        ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xE005080A);
        ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);

        // the big preview of the hovered (or worn) entry
        int worn = tb.get.getAsInt();
        int show = hover >= 0 ? hover : worn;
        if (show >= tb.names.length) show = 0;
        if (tab == 0 && hover >= 0 && Capes.hd(hover) && System.currentTimeMillis() - hoverSince > 250) Capes.request(hover);
        int bw = left - 24, bh = bw * tb.th / tb.tw;
        if (bh > ph - 130) {
            bh = ph - 130;
            bw = bh * tb.tw / tb.th;
        }
        int bx = px + 12 + (left - 24 - bw) / 2, by = py + 14;
        g.fill(bx - 2, by - 2, bx + bw + 2, by + bh + 2, 0x40000000);
        picture(g, show, bx, by, bw, bh, true);
        String name = tb.names[show].replace(" (HD)", "");
        int mid = px + 12 + (left - 24) / 2;
        g.text(this.font, name, mid - this.font.width(name) / 2, by + bh + 8, 0xFFFFFFFF, false);
        String sub = show <= 0 ? "Nothing" : tab == 0 ? (Capes.hd(show) ? CapeArt.STYLE_NAMES[CapeArt.ALL[show - Capes.HD].style()] + "  ·  HD" : "Classic")
                : show >= tb.classic ? "HD" : "Classic";
        g.text(this.font, sub, mid - this.font.width(sub) / 2, by + bh + 20, 0xFF8A949B, false);
        String wornText = show == worn ? "Wearing" : "Click to wear";
        g.text(this.font, wornText, mid - this.font.width(wornText) / 2, by + bh + 34, show == worn ? accent : 0xFF5E676E, false);
        if (tab == 1 || tab == 3 || tab == 4 || tab == 5 || tab == 9 || tab == 10 || tab == 11) {
            String hint = "Visible in third person (F5)";
            g.text(this.font, this.font.plainSubstrByWidth(hint, left - 16), mid - Math.min(left - 16, this.font.width(hint)) / 2, by + bh + 48, 0xFF5E676E, false);
        }

        // outfits: click to wear, shift-click to save what you wear now
        for (int[] b : outfitButtons()) {
            boolean hov = mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + 13;
            String label = b[3] == -1 ? "?" : b[3] == -2 ? "Random outfit" : String.valueOf(b[3] + 1);
            boolean saved = b[3] >= 0 && !outfit(b[3]).isEmpty();
            boolean current = saved && outfit(b[3]).equals(outfitNow());
            ClientSettingsScreen.fillRound(g, b[0], b[1], b[0] + b[2], b[1] + 13, 4, current ? RkeColors.withAlpha(accent, 0x70) : hov ? 0x30FFFFFF : 0x18FFFFFF);
            g.text(this.font, label, b[0] + b[2] / 2 - this.font.width(label) / 2, b[1] + 3, saved || b[3] < 0 ? 0xFFFFFFFF : 0xFF5E676E, false);
            if (hov) {
                String tip = b[3] == -1 ? "Wear a random one of this tab"
                        : b[3] == -2 ? "Wear a random HD cosmetic of every kind"
                        : saved ? "Outfit " + (b[3] + 1) + ": click to wear, shift-click to save over it" : "Outfit " + (b[3] + 1) + ": shift-click to save what you wear";
                g.setTooltipForNextFrame(this.font, Component.literal(tip), mx, my);
            }
        }

        // tabs and filters
        int gx = px + left, gw = pw - left - 12;
        int top = py + 10;
        for (int[] c : chips(gx, gw, py + 10)) {
            String label = chipLabel(c[3]);
            boolean on = c[3] == 2000 ? favOnly : c[3] >= 1000 ? tab == c[3] - 1000 : capeFilter == c[3];
            boolean hov = mx >= c[0] && mx < c[0] + c[2] && my >= c[1] && my < c[1] + 13;
            int fill = on ? RkeColors.withAlpha(accent, c[3] >= 1000 ? 0x70 : 0x50) : hov ? 0x30FFFFFF : 0x18FFFFFF;
            ClientSettingsScreen.fillRound(g, c[0], c[1], c[0] + c[2], c[1] + 13, 4, fill);
            g.text(this.font, label, c[0] + (c[3] >= 1000 ? 6 : 5), c[1] + 3, on ? 0xFFFFFFFF : 0xFFB8C0C6, false);
            top = Math.max(top, c[1] + 20);
        }
        int bottom = py + ph - 14;

        // the grid
        int[] list = shown();
        int tw = tab == 0 ? 30 : tab == 1 ? 72 : tab == 5 ? 32 : tab == 6 ? 24 : tab == 10 ? 30 : 44;
        int th = tw * tb.th / tb.tw;
        int gap = 6;
        int cols = Math.max(1, (gw + gap) / (tw + gap));
        hover = -1;
        g.enableScissor(gx, top, gx + gw, bottom);
        for (int n = 0; n < list.length; n++) {
            int i = list[n];
            int x = gx + (n % cols) * (tw + gap), y = top + (n / cols) * (th + gap) - Math.round(scroll);
            if (y > bottom || y + th < top) continue;
            boolean hov = mx >= x && mx < x + tw && my >= y && my < y + th && my >= top && my < bottom;
            if (hov) {
                if (hoverWas != i) hoverSince = System.currentTimeMillis();
                hover = i;
            }
            g.fill(x - 1, y - 1, x + tw + 1, y + th + 1, i == worn ? accent : hov ? 0xA0FFFFFF : 0x30FFFFFF);
            picture(g, i, x, y, tw, th, false);
            if (i > 0 && fav(tab, i)) g.text(this.font, "\u2764", x + tw - 7, y + 1, 0xFFFF5A6E, true);
        }
        g.disableScissor();
        if (list.length == 0) {
            String none = favOnly ? "No favorites here yet: right-click a cosmetic to add it" : "Nothing found";
            g.text(this.font, none, gx + gw / 2 - this.font.width(none) / 2, top + 20, 0xFF8A949B, false);
        }
        hoverWas = hover;
        int rows = (list.length + cols - 1) / cols;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows * (th + gap) - (bottom - top))));
        int hdCount = 0;
        for (int i : list) if (i >= tb.classic) hdCount++;
        String count = list.length + " " + tb.name.toLowerCase(java.util.Locale.ROOT) + "  ·  " + hdCount + " HD";
        g.text(this.font, count, px + pw - 12 - this.font.width(count), py + ph - 11, 0xFF5E676E, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int[] L = layout();
        int px = L[0], py = L[1], pw = L[2], left = L[4];
        int gx = px + left, gw = pw - left - 12;
        for (int[] b : outfitButtons()) {
            if (mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + 13) {
                java.util.Random rnd = new java.util.Random();
                if (b[3] == -1) {
                    Tab tb = TABS[tab];
                    int i = tb.classic + rnd.nextInt(tb.names.length - tb.classic);
                    tb.set.accept(i);
                    if (tab == 0) Capes.request(i);
                } else if (b[3] == -2) {
                    randomOutfit(rnd);
                } else if (shiftDown()) saveOutfit(b[3], outfitNow());
                else if (!outfit(b[3]).isEmpty()) wearOutfit(outfit(b[3]));
                return true;
            }
        }
        for (int[] c : chips(gx, gw, py + 10)) {
            if (mx >= c[0] && mx < c[0] + c[2] && my >= c[1] && my < c[1] + 13) {
                if (c[3] == 2000) favOnly = !favOnly;
                else if (c[3] >= 1000) {
                    tab = c[3] - 1000;
                    buildAtlas(tab);
                } else capeFilter = c[3];
                scroll = 0;
                hover = -1;
                return true;
            }
        }
        if (hover >= 0 && event.button() == 1) { // right click: favorite
            if (hover > 0) {
                String k = favKey(tab, hover);
                if (!FunConfig.c.wardrobeFavs.remove(k)) FunConfig.c.wardrobeFavs.add(k);
                FunConfig.save();
            }
            return true;
        }
        if (hover >= 0) {
            TABS[tab].set.accept(hover);
            if (tab == 0 && Capes.hd(hover)) Capes.request(hover);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= (float) dy * 30;
        return true;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
