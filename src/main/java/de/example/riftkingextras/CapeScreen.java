package de.example.riftkingextras;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** The cape wardrobe (/mc capes): every cape as a picture, a big preview, click one to wear it. */
public class CapeScreen extends Screen {
    private final Screen parent;
    private float scroll = 0;
    private int filter = -1; // -1 all, -2 classic, else a CapeArt style
    private int hover = -1;
    private long hoverSince = 0;

    private static final int TW = 40, TH = 64; // thumbnail size in the atlas
    private static final int ACOLS = 10;
    private static final Identifier ATLAS = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "cape_atlas");
    private static volatile boolean atlasReady = false, atlasWorking = false;

    public CapeScreen(Screen parent) {
        super(Component.literal("Capes"));
        this.parent = parent;
        buildAtlas();
        if (Capes.hd(MiscConfig.cape)) Capes.request(MiscConfig.cape);
    }

    /** Paints small pictures of all HD capes once, in the background. */
    private static void buildAtlas() {
        if (atlasReady || atlasWorking) return;
        atlasWorking = true;
        Thread t = new Thread(() -> {
            try {
                int n = CapeArt.ALL.length, rows = (n + ACOLS - 1) / ACOLS;
                int w = ACOLS * TW, h = rows * TH;
                int[] px = new int[w * h];
                for (int i = 0; i < n; i++) {
                    int[] f = CapeArt.face(CapeArt.ALL[i], TW, TH);
                    int ox = (i % ACOLS) * TW, oy = (i / ACOLS) * TH;
                    for (int y = 0; y < TH; y++) System.arraycopy(f, y * TW, px, (oy + y) * w + ox, TW);
                }
                Minecraft.getInstance().execute(() -> {
                    NativeImage img = new NativeImage(w, h, false);
                    for (int y = 0; y < h; y++)
                        for (int x = 0; x < w; x++) img.setPixel(x, y, px[y * w + x]);
                    Minecraft.getInstance().getTextureManager().register(ATLAS, new DynamicTexture(() -> "MelonClient cape previews", img));
                    atlasReady = true;
                    atlasWorking = false;
                });
            } catch (Throwable e) {
                atlasWorking = false;
            }
        }, "MelonClient cape previews");
        t.setDaemon(true);
        t.start();
    }

    private List<Integer> shown() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < Capes.NAMES.length; i++) {
            if (filter == -2 && Capes.hd(i)) continue;
            if (filter >= 0 && (!Capes.hd(i) || CapeArt.ALL[i - Capes.HD].style() != filter)) continue;
            out.add(i);
        }
        return out;
    }

    /** Draws the outside of cape i into the box. */
    private void picture(GuiGraphicsExtractor g, int i, int x, int y, int w, int h, boolean big) {
        if (i <= 0) {
            g.fill(x, y, x + w, y + h, 0xFF15191A);
            String s = "Off";
            g.text(this.font, s, x + w / 2 - this.font.width(s) / 2, y + h / 2 - 4, 0xFF8A949B, false);
            return;
        }
        if (!Capes.hd(i)) {
            g.blit(RenderPipelines.GUI_TEXTURED, Capes.classicTexture(i), x, y, 1f, 1f, w, h, 10, 16, 64, 32);
            return;
        }
        int k = i - Capes.HD;
        if (big && Capes.ready(i)) {
            int s = Capes.HD_SCALE;
            g.blit(RenderPipelines.GUI_TEXTURED, Capes.hdTexture(i), x, y, s, s, w, h, 10 * s, 16 * s, 64 * s, 32 * s);
        } else if (atlasReady) {
            int rows = (CapeArt.ALL.length + ACOLS - 1) / ACOLS;
            g.blit(RenderPipelines.GUI_TEXTURED, ATLAS, x, y, (k % ACOLS) * TW, (k / ACOLS) * TH, w, h, TW, TH, ACOLS * TW, rows * TH);
        } else {
            g.fill(x, y, x + w, y + h, 0xFF15191A);
        }
    }

    private int[] layout() {
        int px = 12, py = 12, pw = this.width - 24, ph = this.height - 24;
        int left = Math.min(150, pw / 3);
        return new int[]{px, py, pw, ph, left};
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractBackground(g, mx, my, delta);
        int[] L = layout();
        int px = L[0], py = L[1], pw = L[2], ph = L[3], left = L[4];
        int accent = Theme.accent();
        ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xE005080A);
        ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);

        // the big preview of the hovered (or worn) cape
        int show = hover >= 0 ? hover : MiscConfig.cape;
        if (hover >= 0 && Capes.hd(hover) && System.currentTimeMillis() - hoverSince > 250) Capes.request(hover);
        int bw = left - 24, bh = bw * 16 / 10;
        if (bh > ph - 70) {
            bh = ph - 70;
            bw = bh * 10 / 16;
        }
        int bx = px + 12 + (left - 24 - bw) / 2, by = py + 14;
        g.fill(bx - 2, by - 2, bx + bw + 2, by + bh + 2, 0x40000000);
        picture(g, show, bx, by, bw, bh, true);
        ClientSettingsScreen.outlineRound(g, bx - 1, by - 1, bx + bw + 1, by + bh + 1, 2, 0x30FFFFFF);
        String name = Capes.NAMES[show].replace(" (HD)", "");
        g.text(this.font, name, px + 12 + (left - 24) / 2 - this.font.width(name) / 2, by + bh + 8, 0xFFFFFFFF, false);
        String sub = show <= 0 ? "No cape" : Capes.hd(show) ? CapeArt.STYLE_NAMES[CapeArt.ALL[show - Capes.HD].style()] + "  ·  HD" : "Classic";
        g.text(this.font, sub, px + 12 + (left - 24) / 2 - this.font.width(sub) / 2, by + bh + 20, 0xFF8A949B, false);
        String wornText = show == MiscConfig.cape ? "Wearing" : "Click to wear";
        g.text(this.font, wornText, px + 12 + (left - 24) / 2 - this.font.width(wornText) / 2, by + bh + 34, show == MiscConfig.cape ? accent : 0xFF5E676E, false);

        // filter chips
        int gx = px + left, gw = pw - left - 12;
        int cx = gx, cy = py + 10;
        hover = -1;
        int total = CapeArt.STYLE_NAMES.length + 2;
        for (int k = 0; k < total; k++) {
            int fv = k == 0 ? -1 : k == 1 ? -2 : k - 2;
            String label = fv == -1 ? "All" : fv == -2 ? "Classic" : CapeArt.STYLE_NAMES[fv];
            int w = this.font.width(label) + 10;
            if (cx + w > gx + gw) {
                cx = gx;
                cy += 15;
            }
            boolean on = filter == fv, hov = mx >= cx && mx < cx + w && my >= cy && my < cy + 13;
            ClientSettingsScreen.fillRound(g, cx, cy, cx + w, cy + 13, 4, on ? RkeColors.withAlpha(accent, 0x50) : hov ? 0x30FFFFFF : 0x18FFFFFF);
            g.text(this.font, label, cx + 5, cy + 3, on ? 0xFFFFFFFF : 0xFFB8C0C6, false);
            cx += w + 4;
        }
        int top = cy + 20, bottom = py + ph - 8;
        gridTop = top;

        // the grid
        List<Integer> list = shown();
        int tw = 30, th = 48, gap = 6;
        int cols = Math.max(1, (gw + gap) / (tw + gap));
        g.enableScissor(gx, top, gx + gw, bottom);
        for (int n = 0; n < list.size(); n++) {
            int i = list.get(n);
            int x = gx + (n % cols) * (tw + gap), y = top + (n / cols) * (th + gap) - Math.round(scroll);
            if (y > bottom || y + th < top) continue;
            boolean hov = mx >= x && mx < x + tw && my >= y && my < y + th && my >= top && my < bottom;
            if (hov) {
                if (hoverWas != i) hoverSince = System.currentTimeMillis();
                hover = i;
            }
            boolean worn = i == MiscConfig.cape;
            g.fill(x - 1, y - 1, x + tw + 1, y + th + 1, worn ? accent : hov ? 0xA0FFFFFF : 0x30FFFFFF);
            picture(g, i, x, y, tw, th, false);
        }
        g.disableScissor();
        hoverWas = hover;
        int rows = (list.size() + cols - 1) / cols;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows * (th + gap) - (bottom - top))));
        String count = list.size() + " capes";
        g.text(this.font, count, px + pw - 12 - this.font.width(count), py + ph - 2 - 10, 0xFF5E676E, false);
    }

    private int gridTop = 0, hoverWas = -1;

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int[] L = layout();
        int px = L[0], py = L[1], pw = L[2], left = L[4];
        int gx = px + left, gw = pw - left - 12;
        // chips (same layout as drawn)
        int cx = gx, cy = py + 10;
        int total = CapeArt.STYLE_NAMES.length + 2;
        for (int k = 0; k < total; k++) {
            int fv = k == 0 ? -1 : k == 1 ? -2 : k - 2;
            String label = fv == -1 ? "All" : fv == -2 ? "Classic" : CapeArt.STYLE_NAMES[fv];
            int w = this.font.width(label) + 10;
            if (cx + w > gx + gw) {
                cx = gx;
                cy += 15;
            }
            if (mx >= cx && mx < cx + w && my >= cy && my < cy + 13) {
                filter = fv;
                scroll = 0;
                return true;
            }
            cx += w + 4;
        }
        if (hover >= 0) {
            MiscConfig.cape = hover;
            MiscConfig.save();
            if (Capes.hd(hover)) Capes.request(hover);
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
