package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Price alerts: /mc alert <price> <item> tells you (popup + chat) when the item can be bought for that price or less
 * (Bazaar or lowest BIN). /mc alert lists them, /mc alert remove <number> deletes one.
 */
public final class PriceAlerts {
    private PriceAlerts() {}

    public static final class Alert {
        public String name;
        public String id;
        public double price;
        public long lastFired;
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-pricealerts.json");
    private static List<Alert> alerts;
    private static int ticks = 0;

    private static List<Alert> all() {
        if (alerts == null) {
            try {
                if (Files.exists(FILE)) alerts = new Gson().fromJson(Files.readString(FILE, StandardCharsets.UTF_8), new TypeToken<List<Alert>>() {}.getType());
            } catch (Exception ignored) {
            }
            if (alerts == null) alerts = new ArrayList<>();
        }
        return alerts;
    }

    private static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(all()), StandardCharsets.UTF_8);
        } catch (Exception ignored) {
        }
    }

    static String add(String priceText, String name) {
        double p;
        try {
            p = Extras.calc(priceText);
        } catch (RuntimeException e) {
            return "Use a price like 1.5m or 250k.";
        }
        Alert a = new Alert();
        a.name = name;
        a.id = DropPrices.id(name);
        a.price = p;
        all().add(a);
        save();
        return "I will tell you when " + name + " costs " + TrackerHud.fmt(Math.round(p)) + " or less.";
    }

    static List<String> list() {
        List<String> out = new ArrayList<>();
        int i = 1;
        for (Alert a : all()) out.add("§f" + (i++) + ". §7" + a.name + " §8<= §6" + TrackerHud.fmt(Math.round(a.price)));
        if (out.isEmpty()) out.add("§7No price alerts. /mc alert <price> <item>");
        return out;
    }

    static String remove(int n) {
        if (n < 1 || n > all().size()) return "There is no alert " + n + ".";
        Alert a = all().remove(n - 1);
        save();
        return "Alert for " + a.name + " removed.";
    }

    private static double current(String id) {
        double v = DropPrices.bazaarBuyById(id);
        if (v > 0) return v;
        return DropPrices.bin(id);
    }

    static void tick() {
        if (++ticks % 600 != 0 || all().isEmpty()) return; // every 30 seconds
        long now = System.currentTimeMillis();
        for (Alert a : all()) {
            double c = current(a.id);
            if (c > 0 && c <= a.price && now - a.lastFired > 30 * 60_000L) {
                a.lastFired = now;
                save();
                Titles.show("alert" + a.id, a.name + ": " + TrackerHud.fmt(Math.round(c)), 0xFF55FF55, 4000, true);
                ChatOut.send(Component.literal("§a[Melon] §aPrice alert: §f" + a.name + "§7 is now §6" + TrackerHud.fmt(Math.round(c))
                        + "§7 (your limit " + TrackerHud.fmt(Math.round(a.price)) + ")."));
            }
        }
    }
}
