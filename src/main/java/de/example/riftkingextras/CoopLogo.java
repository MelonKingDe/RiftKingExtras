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

    record Logo(Identifier id, int width, int height) {}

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
                    out.add(new Logo(id, img.getWidth(), img.getHeight()));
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
            if (best == null || (float) l.width() / l.height() > (float) best.width() / best.height()) best = l; // the wordmark is the widest
        }
        cached = best;
        return cached;
    }

    static void reset() {
        cachedFor = null;
    }
}
