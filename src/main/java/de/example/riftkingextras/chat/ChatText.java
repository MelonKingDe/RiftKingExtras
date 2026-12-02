package de.example.riftkingextras.chat;

import com.google.common.collect.MapMaker;
import de.example.riftkingextras.StylizedChat;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;

/** Plain text of chat messages (without the badges, heads and counters RKE adds) and the rule matching. */
public final class ChatText {
    private ChatText() {}

    /** Plain original text of components RKE changed, keyed by identity. */
    private static final Map<Component, String> ORIGINAL = new MapMaker().weakKeys().makeMap();
    private static final Map<Component, String> CACHE = new MapMaker().weakKeys().makeMap();
    private static final Map<Component, String> SENDER = new MapMaker().weakKeys().makeMap();
    private static final Map<String, Pattern> PATTERNS = new java.util.concurrent.ConcurrentHashMap<>();

    /** What RKE needs to build a message again with other settings (heads, badges, counter). */
    public record Decor(Component original, String plain, String sender, int count) {}

    private static final Map<Component, Decor> DECOR = new MapMaker().weakKeys().makeMap();

    public static void remember(Component changed, Component original, String originalPlain, String sender, int count) {
        ORIGINAL.put(changed, originalPlain);
        if (sender != null) SENDER.put(changed, sender);
        DECOR.put(changed, new Decor(original, originalPlain, sender, count));
    }

    public static Decor decor(Component c) {
        return DECOR.get(c);
    }

    public static String plain(Component c) {
        if (c == null) return "";
        String o = ORIGINAL.get(c);
        if (o != null) return o;
        return CACHE.computeIfAbsent(c, k -> strip(k.getString()));
    }

    public static String plain(GuiMessage m) {
        return m == null ? "" : plain(m.content());
    }

    public static String sender(GuiMessage m) {
        if (m == null) return null;
        String s = SENDER.get(m.content());
        if (s != null) return s;
        return StylizedChat.senderOf(plain(m), name -> false);
    }

    /**
     * Plain text for the rules: without color codes, and without invisible characters (zero-width, format and
     * private-use characters that other mods put into messages, e.g. for their own badges), trimmed at the start.
     */
    public static String strip(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '§' && i + 1 < s.length()) {
                i++;
                continue;
            }
            int type = Character.getType(c);
            if (type == Character.FORMAT || type == Character.PRIVATE_USE || type == Character.CONTROL || c == '​') continue;
            b.append(c);
        }
        int start = 0;
        while (start < b.length() && Character.isWhitespace(b.charAt(start))) start++;
        return b.substring(start);
    }

    /** The last chat messages with their plain text and the tabs they match (for /rke chatdebug). */
    public static String debugDump(int count) {
        StringBuilder out = new StringBuilder();
        de.example.riftkingextras.mixin.ChatComponentAccessor chat = ChatCore.chat();
        if (chat == null) return "";
        java.util.List<GuiMessage> all = chat.rke$all();
        for (int i = Math.min(count, all.size()) - 1; i >= 0; i--) {
            GuiMessage m = all.get(i);
            String raw = m.content().getString();
            String plain = plain(m), sender = sender(m);
            StringBuilder tabs = new StringBuilder();
            for (ChatSettings.Tab t : ChatSettings.d.tabs) if (matchesTab(t, plain, sender)) tabs.append(t.name).append(' ');
            out.append("plain: ").append(escape(plain)).append('\n');
            out.append("raw:   ").append(escape(raw)).append('\n');
            out.append("sender: ").append(sender).append("  tabs: ").append(tabs).append("\n\n");
        }
        return out.toString();
    }

    private static String escape(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c < 0x20 || c > 0x7e) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
        }
        return b.toString();
    }

    public static String myName() {
        try {
            return Minecraft.getInstance().getUser().getName();
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean matches(ChatSettings.Rule r, String plain, String sender) {
        if (r == null || !r.enabled) return false;
        String v = r.value == null ? "" : r.value;
        switch (r.type) {
            case "EVERYTHING":
                return true;
            case "MY_NAME": {
                String me = myName();
                if (me.isEmpty()) return false;
                if (me.equalsIgnoreCase(sender)) return false;  // not your own messages
                return Pattern.compile("(?i)(?<![A-Za-z0-9_])" + Pattern.quote(me) + "(?![A-Za-z0-9_])").matcher(plain).find();
            }
            case "PLAYER":
                return sender != null && sender.equalsIgnoreCase(v.trim());
            case "STARTS_WITH":
                return !v.isEmpty() && plain.regionMatches(true, 0, v, 0, v.length());
            case "REGEX": {
                if (v.isEmpty()) return false;
                Pattern p = PATTERNS.computeIfAbsent(v, k -> {
                    try {
                        return Pattern.compile(k, Pattern.CASE_INSENSITIVE);
                    } catch (PatternSyntaxException e) {
                        return Pattern.compile("(?!)");
                    }
                });
                return p.matcher(plain).find();
            }
            default:  // WORD
                return !v.isEmpty() && plain.toLowerCase(Locale.ROOT).contains(v.toLowerCase(Locale.ROOT));
        }
    }

    public static boolean matchesTab(ChatSettings.Tab tab, String plain, String sender) {
        for (ChatSettings.Rule r : tab.rules) if (matches(r, plain, sender)) return true;
        return false;
    }

    /** How a rule reads in a list, e.g. 'starts with "Guild >"'. */
    public static String describe(ChatSettings.Rule r) {
        String v = r.value == null ? "" : r.value;
        return switch (r.type) {
            case "EVERYTHING" -> "every message";
            case "MY_NAME" -> "your name";
            case "PLAYER" -> "player " + v;
            case "STARTS_WITH" -> "starts with \"" + v + "\"";
            case "REGEX" -> "matches /" + v + "/";
            default -> "contains \"" + v + "\"";
        };
    }

    public static String typeName(String type) {
        return switch (type) {
            case "EVERYTHING" -> "Everything";
            case "MY_NAME" -> "My name";
            case "PLAYER" -> "A player";
            case "STARTS_WITH" -> "Starts with";
            case "REGEX" -> "Something else";
            default -> "A word";
        };
    }
}
