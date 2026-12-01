package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Settings of the held item (first person), stored in config/riftkingextras-viewmodel.json. Offsets, scales and
 * rotations are kept as whole numbers (hundredths for offsets and scales, tenths of a degree for rotations).
 */
public final class ViewmodelConfig {
    public static volatile boolean enabled = false;
    public static volatile boolean noHaste = false;       // swing speed ignores Haste and Mining Fatigue
    public static volatile boolean noEquip = false;       // no lowering / raising when the item changes
    public static volatile boolean applyToHand = true;   // offset, size and rotation also for the empty hand
    public static volatile int swingSpeed = 100;          // percent, 100 = normal
    public static volatile int offX = 0, offY = 0, offZ = 0;           // hundredths of a block
    public static volatile int scaleX = 100, scaleY = 100, scaleZ = 100; // percent
    public static volatile int rotX = 0, rotY = 0, rotZ = 0;           // tenths of a degree

    public static volatile boolean afkEnabled = false;    // the cosmetic idle animation
    public static volatile int afkSeconds = 5;
    public static volatile int afkStyle = 0;              // 0 = Inspect, 1 = Spin, 2 = Flip
    public static volatile int afkSpeed = 100;            // percent

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-viewmodel.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static class Data {
        boolean enabled = false, noHaste = false, noEquip = false, afkEnabled = false, applyToHand = true;
        int swingSpeed = 100, offX = 0, offY = 0, offZ = 0, scaleX = 100, scaleY = 100, scaleZ = 100, rotX = 0, rotY = 0, rotZ = 0;
        int afkSeconds = 5, afkStyle = 0, afkSpeed = 100;
    }

    private ViewmodelConfig() {}

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public static void load() {
        try {
            if (!Files.exists(FILE)) return;
            Data d = GSON.fromJson(Files.readString(FILE), Data.class);
            if (d == null) return;
            enabled = d.enabled; noHaste = d.noHaste; noEquip = d.noEquip; afkEnabled = d.afkEnabled; applyToHand = d.applyToHand;
            swingSpeed = clamp(d.swingSpeed, 10, 300);
            offX = clamp(d.offX, -200, 200); offY = clamp(d.offY, -200, 200); offZ = clamp(d.offZ, -200, 200);
            scaleX = clamp(d.scaleX, 10, 300); scaleY = clamp(d.scaleY, 10, 300); scaleZ = clamp(d.scaleZ, 10, 300);
            rotX = clamp(d.rotX, -1800, 1800); rotY = clamp(d.rotY, -1800, 1800); rotZ = clamp(d.rotZ, -1800, 1800);
            afkSeconds = clamp(d.afkSeconds, 2, 60); afkStyle = clamp(d.afkStyle, 0, 2); afkSpeed = clamp(d.afkSpeed, 25, 300);
        } catch (Exception ignored) {}
    }

    public static synchronized void save() {
        try {
            Data d = new Data();
            d.enabled = enabled; d.noHaste = noHaste; d.noEquip = noEquip; d.afkEnabled = afkEnabled; d.applyToHand = applyToHand;
            d.swingSpeed = swingSpeed; d.offX = offX; d.offY = offY; d.offZ = offZ;
            d.scaleX = scaleX; d.scaleY = scaleY; d.scaleZ = scaleZ; d.rotX = rotX; d.rotY = rotY; d.rotZ = rotZ;
            d.afkSeconds = afkSeconds; d.afkStyle = afkStyle; d.afkSpeed = afkSpeed;
            Files.writeString(FILE, GSON.toJson(d));
        } catch (Exception ignored) {}
    }

    /** Back to the normal look (the AFK animation settings stay). */
    public static void resetTransform() {
        noHaste = false; noEquip = false; swingSpeed = 100;
        offX = offY = offZ = 0;
        scaleX = scaleY = scaleZ = 100;
        rotX = rotY = rotZ = 0;
    }
}
