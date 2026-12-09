package de.example.riftkingextras;

import net.minecraft.network.chat.Component;

import java.time.LocalTime;
import java.util.regex.Pattern;

/**
 * Spam filters for the SkyBlock chat (ability cooldowns, hits of Implosion and friends, Autopet, heals, teleport pads,
 * blocks in the way, combo messages, show-off messages) and reminders a minute before the Dark Auction and before
 * every Jacob's Contest.
 */
public final class ChatFilters {
    private ChatFilters() {}

    public enum Filter {
        COOLDOWN("Ability cooldowns", "^(?:This ability is on cooldown for |This item is on cooldown).*"),
        HITS("Implosion, Molten Wave, Spirit Sceptre hits", "^Your (?:Implosion|Molten Wave|Spirit Sceptre|Giant's Sword|Ink Wand|Wither Impact) hit .*"),
        AUTOPET("Autopet", "^Autopet equipped your .*"),
        HEAL("Heal messages", "^(?:You healed yourself for |.+ healed you for ).*"),
        TELEPORT("Teleport pads", "^(?:Warped from the .* Teleport Pad to the .* Teleport Pad!|This Teleport Pad does not have a destination set!)$"),
        BLOCKS("Blocks in the way", "^There are blocks in the way!$"),
        COMBO("Combo messages", "^(?:\\+\\d+ Kill Combo.*|Your Kill Combo has expired!.*)"),
        SHOWOFF("Show-off messages", "^.+ is (?:holding|wearing|friends with a) \\[.*\\]$"),
        MANA("Not enough mana", "^You do not have enough mana to do this!$");

        public final String label;
        final Pattern pattern;

        Filter(String label, String regex) {
            this.label = label;
            this.pattern = Pattern.compile(regex);
        }

        public boolean on() {
            return (MiscConfig.chatFilters & (1 << ordinal())) != 0;
        }

        public void set(boolean v) {
            MiscConfig.chatFilters = v ? MiscConfig.chatFilters | (1 << ordinal()) : MiscConfig.chatFilters & ~(1 << ordinal());
            MiscConfig.save();
        }
    }

    /** False hides the message. */
    static boolean allow(Component message, boolean overlay) {
        if (overlay || !SkyBlockState.onSkyBlock || MiscConfig.chatFilters == 0) return true;
        String t = message.getString().replaceAll("§.", "").trim();
        for (Filter f : Filter.values()) if (f.on() && f.pattern.matcher(t).matches()) return false;
        return true;
    }

    private static int lastMinute = -1;

    static void tick() {
        if (!SkyBlockState.onSkyBlock) return;
        LocalTime now = LocalTime.now();
        int minute = now.getMinute();
        if (minute == lastMinute) return;
        lastMinute = minute;
        if (MiscConfig.remindDarkAuction && minute == 54) {
            Titles.show("event", "Dark Auction in 1 minute", 0xFFAA00AA, 3500, true);
            ChatOut.send(Component.literal("§a[Melon] §5Dark Auction §7starts in 1 minute."));
        }
        if (MiscConfig.remindJacob && minute == 14) {
            Titles.show("event", "Jacob's Contest in 1 minute", 0xFFFFAA00, 3500, true);
            ChatOut.send(Component.literal("§a[Melon] §6Jacob's Contest §7starts in 1 minute."));
        }
    }
}
