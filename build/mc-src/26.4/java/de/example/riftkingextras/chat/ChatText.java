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
        Decor dc = new Decor(original, originalPlain, sender, count);
        DECOR.put(changed, dc);
        try {
            BY_TEXT.put(changed.getString(), dc);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Other mods sometimes replace a chat message by a copy of it. The copy is a new object, so it is also found by
     * its text.
     */
    private static final Map<String, Decor> BY_TEXT = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Decor> eldest) {
            return size() > 4000;
        }
    });

    private static Decor byText(Component c) {
        try {
            Decor dc = BY_TEXT.get(c.getString());
            if (dc != null) {
                ORIGINAL.put(c, dc.plain());
                if (dc.sender() != null) SENDER.put(c, dc.sender());
                DECOR.put(c, dc);
            }
            return dc;
        } catch (Throwable t) {
            return null;
        }
    }

    public static Decor decor(Component c) {
        Decor dc = DECOR.get(c);
        return dc != null ? dc : byText(c);
    }

    public static String plain(Component c) {
        if (c == null) return "";
        String o = ORIGINAL.get(c);
        if (o != null) return o;
        Decor dc = byText(c);
        if (dc != null) return dc.plain();
        return CACHE.computeIfAbsent(c, k -> strip(styledPlain(k)));
    }

    public static String plain(GuiMessage m) {
        return m == null ? "" : plain(m.content());
    }

    /**
     * The text of a message as the rules expect it, also when it already carries RKE badges: a channel badge reads
     * as "Guild >" again, name backgrounds and spacing are left out.
     */
    private static String styledPlain(Component c) {
        StringBuilder b = new StringBuilder();
        try {
            c.visitUnbounded((style, text) -> {
                if (style.getFont() instanceof net.minecraft.network.chat.FontDescription.Resource r && r.id().getNamespace().equals("riftkingextras")) {
                    String path = r.id().getPath();
                    if (path.startsWith("pillbg_") || path.equals("space")) return java.util.Optional.empty();
                    if (path.startsWith("pill_")) {
                        String t = text.replace("\u200b", "");
                        String inner = t.startsWith("[") && t.endsWith("]") && t.length() > 2 ? t.substring(1, t.length() - 1) : t;
                        for (String ch : new String[]{"Party", "Guild", "Officer", "Co-op", "Friend", "Discord"}) {
                            if (ch.equalsIgnoreCase(inner)) {
                                b.append(ch).append(" >");
                                return java.util.Optional.empty();
                            }
                        }
                        b.append(t);
                        return java.util.Optional.empty();
                    }
                }
                b.append(text);
                return java.util.Optional.empty();
            }, net.minecraft.network.chat.Style.EMPTY);
        } catch (Throwable t) {
            return c.getString();
        }
        return b.toString();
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
            if (c == ' ' && b.length() > 0 && b.charAt(b.length() - 1) == ' ') continue;  // a removed symbol left two spaces
            b.append(c);
        }
        int start = 0;
        while (start < b.length() && Character.isWhitespace(b.charAt(start))) start++;
        return b.substring(start);
    }

    /** The last chat messages with their plain text and the tabs they match (for /mc chatdebug). */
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
                Pattern p = PATTERNS.computeIfAbsent("\u0000me:" + me, k -> Pattern.compile("(?i)(?<![A-Za-z0-9_])" + Pattern.quote(me) + "(?![A-Za-z0-9_])"));
                return p.matcher(plain).find();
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
