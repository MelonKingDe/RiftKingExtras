package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Chat fun: :codes: in received chat become symbols (:heart: -> ❤, :shrug: -> ¯\_(ツ)_/¯ ...), and a ping sound plus a
 * marker when someone writes your name.
 */
public final class ChatFun {
    private ChatFun() {}

    static final Map<String, String> EMOTES = new LinkedHashMap<>();

    static {
        EMOTES.put(":heart:", "❤");
        EMOTES.put(":star:", "★");
        EMOTES.put(":yes:", "✔");
        EMOTES.put(":no:", "✖");
        EMOTES.put(":sun:", "☀");
        EMOTES.put(":cloud:", "☁");
        EMOTES.put(":music:", "♫");
        EMOTES.put(":coffee:", "☕");
        EMOTES.put(":sword:", "⚔");
        EMOTES.put(":flower:", "✿");
        EMOTES.put(":snowman:", "☃");
        EMOTES.put(":arrow:", "➜");
        EMOTES.put(":smile:", "☺");
        EMOTES.put(":sparkle:", "✧");
        EMOTES.put(":shrug:", "¯\\_(ツ)_/¯");
        EMOTES.put(":tableflip:", "(╯°□°)╯︵ ┻━┻");
        EMOTES.put(":unflip:", "┬─┬ ノ( ゜-゜ノ)");
        EMOTES.put(":yay:", "\\(^o^)/");
        EMOTES.put(":magic:", "(ノ◕ヮ◕)ノ*:･ﾟ✧");
        EMOTES.put(":lenny:", "( ͡° ͜ʖ ͡°)");
        EMOTES.put(":melon:", "◕‿◕ ✿");
        EMOTES.put(":skull:", "☠");
        EMOTES.put(":crown:", "♛");
        EMOTES.put(":peace:", "☮");
        EMOTES.put(":yinyang:", "☯");
        EMOTES.put(":moon:", "☾");
        EMOTES.put(":umbrella:", "☂");
        EMOTES.put(":phone:", "☎");
        EMOTES.put(":mail:", "✉");
        EMOTES.put(":pencil:", "✎");
        EMOTES.put(":plane:", "✈");
        EMOTES.put(":sad:", "☹");
        EMOTES.put(":disapprove:", "ಠ_ಠ");
        EMOTES.put(":bear:", "ʕ•ᴥ•ʔ");
        EMOTES.put(":cute:", "(◕‿◕)");
        EMOTES.put(":dance:", "┏(・o･)┛♪");
        EMOTES.put(":wave:", "(^_^)/");
        EMOTES.put(":star2:", "✦");
        EMOTES.put(":snow:", "❄");
        EMOTES.put(":check:", "✓");
        EMOTES.put(":cross:", "✗");
        EMOTES.put(":note:", "♪");
        EMOTES.put(":spade:", "♠");
        EMOTES.put(":club:", "♣");
        EMOTES.put(":diamond:", "♦");
        EMOTES.put(":hearts:", "♥");
        EMOTES.put(":infinity:", "∞");
        EMOTES.put(":shy:", "(⁄ ⁄•⁄ω⁄•⁄ ⁄)");
        EMOTES.put(":owo:", "(・ω・)");
        EMOTES.put(":rage:", "(ノಠ益ಠ)ノ彡┻━┻");
    }

    private record Seg(String text, Style style) {}

    static void init() {
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (overlay) return message;
            try {
                Component out = message;
                if (MiscConfig.chatEmotes) out = emotes(out);
                if (MiscConfig.mentionPing) out = mention(out);
                return out;
            } catch (RuntimeException e) {
                return message;
            }
        });
    }

    private static Component emotes(Component message) {
        String plain = message.getString();
        if (plain.indexOf(':') < 0) return message;
        boolean any = false;
        for (String k : EMOTES.keySet()) if (plain.contains(k)) { any = true; break; }
        if (!any) return message;
        List<Seg> segs = new ArrayList<>();
        message.visitUnbounded((style, text) -> {
            if (!text.isEmpty()) segs.add(new Seg(text, style));
            return Optional.empty();
        }, Style.EMPTY);
        MutableComponent out = Component.empty();
        for (Seg s : segs) {
            String t = s.text();
            for (Map.Entry<String, String> e : EMOTES.entrySet()) if (t.contains(e.getKey())) t = t.replace(e.getKey(), e.getValue());
            out.append(Component.literal(t).setStyle(s.style()));
        }
        return out;
    }

    private static long lastPing = 0;

    private static Component mention(Component message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return message;
        String me = mc.player.getName().getString();
        String plain = message.getString().replaceAll("§.", "");
        int colon = plain.indexOf(": ");
        if (colon < 0 || me == null || me.isEmpty()) return message;
        String sender = plain.substring(0, colon), body = plain.substring(colon + 2);
        if (sender.contains(me) || sender.length() > 60) return message; // your own message or not a chat line
        if (!body.toLowerCase(Locale.ROOT).matches("(?s).*\\b" + java.util.regex.Pattern.quote(me.toLowerCase(Locale.ROOT)) + "\\b.*")) return message;
        long now = System.currentTimeMillis();
        if (now - lastPing > 1500) {
            lastPing = now;
            try {
                mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 1.6f, 0.6f));
            } catch (Throwable ignored) {
            }
        }
        Companion.react("Someone said your name!");
        return Component.literal("➤ ").withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD).append(message);
    }
}
