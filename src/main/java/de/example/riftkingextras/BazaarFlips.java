package de.example.riftkingextras;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Bazaar flip ideas in chat (only information, you trade yourself):
 * /mc flips: items with the biggest gap between buy order and sell offer, weighted by how much is traded;
 * /mc npcflips: items you can buy on the Bazaar for less than an NPC pays.
 */
public final class BazaarFlips {
    private BazaarFlips() {}

    private static Map<String, String> names() {
        Map<String, String> m = new HashMap<>();
        for (DropPrices.ItemInfo i : DropPrices.items()) m.put(i.id(), i.name());
        return m;
    }

    private static String name(Map<String, String> names, String id) {
        String n = names.get(id);
        if (n != null) return n;
        String s = id.toLowerCase(Locale.ROOT).replace('_', ' ');
        return s.isEmpty() ? id : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    static void flips() {
        Map<String, Double> sell = DropPrices.bazaarSellMap(), buy = DropPrices.bazaarBuyMap(), vol = DropPrices.bazaarVolume;
        if (sell.isEmpty()) {
            say("Bazaar prices are still loading, try again in a moment");
            return;
        }
        record F(String id, double order, double offer, double margin, double hourly, double score) {}
        List<F> list = new ArrayList<>();
        for (Map.Entry<String, Double> e : sell.entrySet()) {
            String id = e.getKey();
            double order = e.getValue(); // what buy orders pay
            Double offer = buy.get(id); // what sell offers ask
            Double v = vol.get(id);
            if (offer == null || v == null || order < 50 || offer <= order) continue;
            double margin = offer * 0.9875 - order; // the tax on sell offers
            double hourly = v / 168.0;
            if (margin <= 0 || hourly < 20) continue;
            double score = margin * Math.min(hourly, 2000);
            list.add(new F(id, order, offer, margin, hourly, score));
        }
        list.sort((a, b) -> Double.compare(b.score, a.score));
        Map<String, String> names = names();
        say("Bazaar flips (buy order -> sell offer, after tax):");
        for (int i = 0; i < Math.min(10, list.size()); i++) {
            F f = list.get(i);
            ChatOut.send(Component.literal(String.format(Locale.ROOT, " \u00a7f%s \u00a77%s \u2192 %s \u00a7a+%s each \u00a78(%.0f%%, %s/h traded)",
                    name(names, f.id), ProfileViewerScreen.big(f.order), ProfileViewerScreen.big(f.offer), ProfileViewerScreen.big(f.margin),
                    f.margin / f.order * 100, ProfileViewerScreen.big(f.hourly))));
        }
        say("Prices move all the time; check them in the Bazaar before you trade");
    }

    static void npcFlips() {
        Map<String, Double> buy = DropPrices.bazaarBuyMap(), npc = DropPrices.npcMap();
        if (buy.isEmpty() || npc.isEmpty()) {
            say("Prices are still loading, try again in a moment");
            return;
        }
        record F(String id, double cost, double npc, double profit) {}
        List<F> list = new ArrayList<>();
        for (Map.Entry<String, Double> e : buy.entrySet()) {
            Double n = npc.get(e.getKey());
            if (n == null || e.getValue() <= 0) continue;
            double profit = n - e.getValue();
            if (profit > 0.5) list.add(new F(e.getKey(), e.getValue(), n, profit));
        }
        list.sort((a, b) -> Double.compare(b.profit, a.profit));
        Map<String, String> names = names();
        if (list.isEmpty()) {
            say("No item is cheaper on the Bazaar than an NPC pays right now");
            return;
        }
        say("Buy instantly on the Bazaar, sell to an NPC:");
        for (int i = 0; i < Math.min(10, list.size()); i++) {
            F f = list.get(i);
            ChatOut.send(Component.literal(String.format(Locale.ROOT, " \u00a7f%s \u00a77%s \u2192 NPC %s \u00a7a+%s each",
                    name(names, f.id), ProfileViewerScreen.big(f.cost), ProfileViewerScreen.big(f.npc), ProfileViewerScreen.big(f.profit))));
        }
        say("NPCs only buy a limited amount per day");
    }

    private static void say(String s) {
        ChatOut.send(Component.literal("\u00a7a[Melon] \u00a77" + s));
    }
}
