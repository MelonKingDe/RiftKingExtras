package de.example.riftkingextras;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The partner logo for the co-op mode: an image that the partner's own mod brings with it (e.g. the NoRisk Client logo
 * from the installed NoRisk mod). Nothing is copied: the texture is only shown if that mod is installed. Found
 * automatically (a "logo" texture of the partner's namespace, the widest one), or set with /mc coop logo <id>.
 */
final class CoopLogo {
    private CoopLogo() {}

    /** A logo texture with the visible part (without empty border): u, v, cw, ch. */
    record Logo(Identifier id, int width, int height, int u, int v, int cw, int ch, float band, float bandMid) {}

    /**
     * Height of the lettering inside a logo, as a part of the visible height (band) and where its middle is (bandMid):
     * the rows with many filled pixels are the letters, a tall symbol (lightning bolt, melon) only fills a few per row.
     * So two logos can be scaled to the same letter height, which is what makes them look the same size.
     */
    static float[] textBand(NativeImage img, int x0, int y0, int w, int h) {
        int[] rows = new int[h];
        int max = 0;
        for (int y = 0; y < h; y++) {
            int c = 0;
            for (int x = 0; x < w; x++) if ((img.getPixel(x0 + x, y0 + y) >>> 24) > 16) c++;
            rows[y] = c;
            max = Math.max(max, c);
        }
        int first = -1, last = -1;
        for (int y = 0; y < h; y++) {
            if (rows[y] > max * 0.35f) {
                if (first < 0) first = y;
                last = y;
            }
        }
        if (first < 0) return new float[]{1f, 0.5f};
        return new float[]{(last - first + 1) / (float) h, (first + last + 1) / 2f / h};
    }

    private static float[] ownBand = null;

    /** The letter band of the MELON CLIENT logo (measured once). */
    static float[] ownBand() {
        if (ownBand != null) return ownBand;
        ownBand = new float[]{0.44f, 0.50f};
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/inv_logo.png"));
            if (res.isPresent()) {
                try (InputStream in = res.get().open(); NativeImage img = NativeImage.read(in)) {
                    ownBand = textBand(img, 0, 0, img.getWidth(), img.getHeight());
                }
            }
        } catch (Exception ignored) {
        }
        return ownBand;
    }

    /** True while MelonClient draws the co-op logo itself (then it must not be hidden). */
    static boolean drawing = false;

    private static Logo cached = null;
    private static String cachedFor = null;

    /** All textures in the resource packs and mods whose path contains "logo", outside Minecraft and MelonClient. */
    static List<Logo> candidates() {
        List<Logo> out = new ArrayList<>();
        try {
            var rm = Minecraft.getInstance().getResourceManager();
            var found = rm.listResources("textures", id -> id.getPath().toLowerCase(Locale.ROOT).contains("logo") && id.getPath().endsWith(".png"));
            for (var e : found.entrySet()) {
                Identifier id = e.getKey();
                String ns = id.getNamespace();
                if (ns.equals("minecraft") || ns.equals(RiftKingExtrasClient.MOD_ID) || ns.equals("realms")) continue;
                try (InputStream in = e.getValue().open(); NativeImage img = NativeImage.read(in)) {
                    int w = img.getWidth(), h = img.getHeight(), x0 = w, y0 = h, x1 = -1, y1 = -1;
                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) {
                            if ((img.getPixel(x, y) >>> 24) > 16) {
                                if (x < x0) x0 = x;
                                if (y < y0) y0 = y;
                                if (x > x1) x1 = x;
                                if (y > y1) y1 = y;
                            }
                        }
                    }
                    if (x1 < 0) continue;
                    float[] band = textBand(img, x0, y0, x1 - x0 + 1, y1 - y0 + 1);
                    out.add(new Logo(id, w, h, x0, y0, x1 - x0 + 1, y1 - y0 + 1, band[0], band[1]));
                } catch (Exception ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        out.sort(Comparator.comparing((Logo l) -> l.id().toString()));
        return out;
    }

    /** The logo to show, or null: the one set by hand, else the widest logo of a namespace that matches the partner name. */
    static Logo get() {
        String key = MiscConfig.coopLogo + "|" + MiscConfig.coopPartner;
        if (key.equals(cachedFor)) return cached;
        cachedFor = key;
        cached = null;
        List<Logo> all = candidates();
        if (!MiscConfig.coopLogo.isBlank()) {
            for (Logo l : all) if (l.id().toString().equals(MiscConfig.coopLogo.trim())) cached = l;
            return cached;
        }
        String partner = MiscConfig.coopPartner.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        boolean norisk = partner.contains("norisk") || partner.contains("nrc");
        Logo best = null;
        for (Logo l : all) {
            String ns = l.id().getNamespace().toLowerCase(Locale.ROOT);
            boolean match = norisk ? ns.contains("nrc") || ns.contains("norisk") : !partner.isEmpty() && (ns.contains(partner) || partner.contains(ns));
            if (!match) continue;
            if (best == null || (float) l.cw() / l.ch() > (float) best.cw() / best.ch()) best = l; // the wordmark is the widest
        }
        cached = best;
        return cached;
    }

    /** While the co-op mode shows the partner logo, the partner mod's own copy of it (e.g. on the HUD) is hidden. */
    static boolean hide(Identifier id) {
        if (drawing || !MiscConfig.coopMode || id == null) return false;
        if (cachedFor == null) get(); // looked up once, again only after /mc coop changes something
        return cached != null && cached.id().equals(id);
    }

    static void reset() {
        cachedFor = null;
    }
}
