package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Alerts that read chat:
 * - Bazaar orders filled and items sold on the Auction House get a big title and a sound, so you notice them while busy.
 * - Rare drops (RARE DROP!, PET DROP!, CRAZY RARE DROP! ...) are written into a drop log: /mc droplog shows the latest.
 * - Deaths of this session are counted: /mc deaths.
 */
public final class MarketAlerts {
    private MarketAlerts() {}

    private static final Pattern BZ_FILLED = Pattern.compile("\\[Bazaar\\] Your (Buy Order|Sell Offer) for (.+?) was filled");
    private static final Pattern AH_SOLD = Pattern.compile("\\[Auction\\] (\\S+) bought (.+?) for ([\\d,]+) coins");
    private static final Pattern DROP = Pattern.compile("^((?:VERY |CRAZY |INSANE |PRAY TO RNGESUS )?RARE DROP!|PET DROP!|RARE REWARD!|DROP!)\\s*(.+)$");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM HH:mm");

    private static int deaths = 0;

    static void init() {
        ClientReceiveMessageEvents.GAME.register((m, overlay) -> {
            if (overlay) return;
            try {
                chat(ScoreboardModel.plain(m).trim());
            } catch (RuntimeException ignored) {
            }
        });
    }

    private static void chat(String s) {
        if (FunConfig.c.marketAlerts) {
            Matcher m = BZ_FILLED.matcher(s);
            if (m.find()) {
                alert((m.group(1).startsWith("Buy") ? "Buy order filled: " : "Sell offer filled: ") + m.group(2), 0xFFFFAA00);
                return;
            }
            m = AH_SOLD.matcher(s);
            if (m.find()) {
                alert("Sold " + m.group(2) + " for " + m.group(3) + " coins", 0xFF55FF55);
                return;
            }
        }
        if (FunConfig.c.dropLog) {
            Matcher d = DROP.matcher(s);
            if (d.find() && SkyBlockState.onSkyBlock) {
                List<String> log = FunConfig.c.drops;
                log.add(0, LocalDateTime.now().format(TIME) + "|" + d.group(1) + "|" + d.group(2).replace("|", "/"));
                while (log.size() > 100) log.remove(log.size() - 1);
                FunConfig.save();
            }
        }
        if (s.startsWith("☠ You ") || s.startsWith("You died") || s.startsWith("☠ You were")) deaths++;
    }

    private static void alert(String text, int color) {
        Titles.show("market", text, color, 3500, false);
        try {
            Minecraft.getInstance().getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f, 0.8f));
        } catch (Throwable ignored) {
        }
    }

    /** /mc droplog: the latest drops in chat. */
    static void showLog() {
        List<String> log = FunConfig.c.drops;
        if (log.isEmpty()) {
            ChatOut.send(Component.literal("§a[Melon] §7No rare drops logged yet"));
            return;
        }
        ChatOut.send(Component.literal("§a[Melon] §7Your latest rare drops:"));
        for (int i = 0; i < Math.min(15, log.size()); i++) {
            String[] p = log.get(i).split("\\|", 3);
            if (p.length < 3) continue;
            String kind = p[1].contains("CRAZY") || p[1].contains("INSANE") || p[1].contains("RNGESUS") ? "§d" : p[1].contains("PET") ? "§6" : "§9";
            ChatOut.send(Component.literal(" §8" + p[0] + " " + kind + p[1] + " §f" + p[2]));
        }
    }

    static int deaths() {
        return deaths;
    }

    static void showDeaths() {
        ChatOut.send(Component.literal("§a[Melon] §7Deaths this session: §f" + deaths));
    }
}
