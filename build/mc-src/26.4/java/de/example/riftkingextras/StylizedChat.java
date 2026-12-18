package de.example.riftkingextras;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;

/**
 * Stylized chat: channel prefixes (Party &gt;, Guild &gt;, Co-op &gt;, [NPC] ...) become small colored badges, and player
 * names in chat become a badge in the color of their Hypixel rank (none gray, VIP/VIP+ green, MVP/MVP+ blue,
 * MVP++ gold, YouTube and staff red). Optionally the rank tag is hidden so only the badge is left.
 *
 * <p>Runs when the message is added to the chat window (after all chat listeners), so other features still see the
 * original text. The badges are a bitmap font (assets/riftkingextras/font/pill_*.json); a zero-width space with an
 * advance of -1 between the glyphs closes the 1 px gap that bitmap fonts leave between characters.
 */
public final class StylizedChat {
    private StylizedChat() {}

    private static final String JOIN = "​";

    private static final Pattern CHANNEL = Pattern.compile("^((?i:Party|Guild|Officer|Co-op|Friend|Discord)) > ");
    private static final Pattern NPC = Pattern.compile("^\\[NPC\\] ");
    private static final String RANK = "(?<rank>\\[(?<r>VIP[^\\]\\sA-Za-z0-9]{0,2}|MVP[^\\]\\sA-Za-z0-9]{0,3}|YOUTUBE|ADMIN|GM|MOD|HELPER|STAFF|OWNER|MOJANG|EVENTS|INNIT|PIG[^\\]\\sA-Za-z0-9]{0,3}|BUILD TEAM|[^\\x00-\\x7F])\\] )?";
    /** Prefixes of SkyBlock and of mods that become a badge. */
    private static final Pattern MOD_PREFIX = Pattern.compile("^\\[(SkyBlock|DyeAddons|FishMod|SkyHanni|FC|RKE|Melon)\\] ");
    /** "[SkyBlock] [MVP+] Name is visiting Your Island!" / "... Your Garden!" */
    private static final Pattern VISIT = Pattern.compile("^\\[SkyBlock\\] " + RANK + "(?<name>[A-Za-z0-9_]{1,16}) is visiting Your (?:Island|Garden)!");
    private static final Pattern PLAYER = Pattern.compile(
            "^(?<chan>(?i:Party|Guild|Officer|Co-op|Friend) > |From |To |\\[FC\\] )?"
                    + "(?<lvl>\\[\\d{1,3}\\] )?"
                    + "(?<sym>(?:[^\\x00-\\x7F]{1,2} ){1,3})?"
                    + RANK
                    + "(?<name>[A-Za-z0-9_]{1,16})"
                    + "(?<grank> \\[[A-Za-z0-9_+ ]{1,12}\\])?(?: \\[[^\\]]{1,24}\\])*(?: [^\\x00-\\x7F]{1,3})?: ");

    private record Seg(String text, Style style) {}

    /**
     * The name of the player who wrote this chat line (plain text), or null. Without a channel, level or rank tag
     * the name only counts when {@code bareNameOk} says so (e.g. the player is in the tab list).
     */
    public static String senderOf(String plain, java.util.function.Predicate<String> bareNameOk) {
        if (plain == null) return null;
        Matcher m = PLAYER.matcher(plain);
        if (!m.find()) return null;
        String name = m.group("name");
        boolean context = m.group("chan") != null || m.group("lvl") != null || m.group("r") != null;
        return context || bareNameOk.test(name) ? name : null;
    }

    private record Rep(int start, int end, Component with) {}

    public static Component process(Component message) {
        if (message == null || !MiscConfig.stylizedChat || !(MiscConfig.stylizedChatPrefixes || MiscConfig.stylizedChatNames)) return message;
        try {
            List<Seg> segs = flatten(message);
            StringBuilder sb = new StringBuilder();
            for (Seg s : segs) sb.append(s.text);
            String plain = sb.toString();
            if (plain.length() < 4 || plain.contains(JOIN)) return message;

            List<Rep> reps = new ArrayList<>();
            int cursor = 0;
            whiteFrom = -1;

            if (MiscConfig.stylizedChatPrefixes) {
                Matcher m = CHANNEL.matcher(plain);
                if (m.find()) {
                    String chan = m.group(1);
                    reps.add(new Rep(0, m.end(), Component.empty().append(badge(chan, channelPalette(chan), styleAt(segs, 0))).append(" ")));
                    cursor = m.end();
                } else {
                    Matcher n = NPC.matcher(plain);
                    Matcher mp = MOD_PREFIX.matcher(plain);
                    if (n.find()) reps.add(new Rep(0, n.end(), Component.empty().append(badge("NPC", "gold", styleAt(segs, 0))).append(" ")));
                    else if (mp.find()) {
                        reps.add(new Rep(0, mp.end(), Component.empty().append(badge(mp.group(1), mp.group(1).toLowerCase(java.util.Locale.ROOT), styleAt(segs, 0))).append(" ")));
                        cursor = mp.end();
                    }
                }
            }

            Matcher visit = MiscConfig.stylizedChatNames ? VISIT.matcher(plain) : null;
            if (visit != null && visit.find()) {
                int ns = visit.start("name"), ne = visit.end("name");
                Style nameStyle = styleAt(segs, ns);
                String rank = visit.group("r");
                String palette = rank != null ? rankPalette(rank) : colorPalette(nameStyle.getColor());
                if (rank != null && MiscConfig.stylizedChatHideRank) reps.add(new Rep(visit.start("rank"), visit.end("rank"), Component.empty()));
                reps.add(new Rep(ns, ne, nameBadge(plain.substring(ns, ne), palette, nameStyle)));
            } else if (MiscConfig.stylizedChatNames) {
                Matcher m = PLAYER.matcher(plain);
                if (m.find()) {
                    int ns = m.start("name"), ne = m.end("name");
                    Style nameStyle = styleAt(segs, ns);
                    String rank = m.group("r");
                    boolean context = m.group("chan") != null || m.group("lvl") != null || rank != null;
                    String palette = rank != null ? rankPalette(rank) : colorPalette(nameStyle.getColor());
                    // Without a channel, level or rank tag only a gray name (a player without rank) counts, so server
                    // lines like "Sacks: ..." stay as they are.
                    if (context || ("gray".equals(palette) && ne - ns >= 3 && nameStyle.getColor() != null)) {
                        if (rank != null && MiscConfig.stylizedChatHideRank && m.start("rank") >= cursor)
                            reps.add(new Rep(m.start("rank"), m.end("rank"), Component.empty()));
                        reps.add(new Rep(ns, ne, nameBadge(plain.substring(ns, ne), palette, nameStyle)));
                        if ("gray".equals(palette) && MiscConfig.stylizedChatWhiteText) whiteFrom = Math.max(ne, m.end() - 2);
                        if (m.group("grank") != null && MiscConfig.stylizedChatHideGuildRank)
                            reps.add(new Rep(m.start("grank"), m.end("grank"), Component.empty()));
                        if (m.group("sym") != null && MiscConfig.stylizedChatHideEmblems && m.start("sym") >= cursor)
                            reps.add(new Rep(m.start("sym"), m.end("sym"), Component.empty()));
                        if (m.group("lvl") != null && MiscConfig.stylizedChatAlignLevels && m.end("lvl") >= cursor) {
                            Component pad = levelPad(m.group("lvl").trim());
                            if (pad != null) reps.add(new Rep(m.end("lvl"), m.end("lvl"), pad));
                        }
                    }
                }
            }
            if (reps.isEmpty()) return message;
            return rebuild(segs, reps);
        } catch (Throwable t) {
            return message;
        }
    }

    /** A badge: "[" + text + "]" in the pill font of the palette, with zero-width joiners between the glyphs. */
    public static MutableComponent badge(String text, String palette, Style base) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < text.length(); i++) sb.append(JOIN).append(text.charAt(i));
        sb.append(JOIN).append(']');
        Style style = base.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "pill_" + palette)))
                .withColor(ChatFormatting.WHITE).withBold(false).withItalic(false).withUnderlined(false)
                .withStrikethrough(false).withObfuscated(false).withoutShadow();
        return Component.literal(sb.toString()).setStyle(style);
    }

    /**
     * A player name as a readable badge: the name in the normal font (white), on a colored background drawn with
     * the pillbg font (rounded ends, filler blocks of 1..8 px, then negative spaces back to the start of the name).
     */
    public static MutableComponent nameBadge(String name, String palette, Style base) {
        Style clean = base.withBold(false).withItalic(false).withUnderlined(false).withStrikethrough(false).withObfuscated(false);
        int w = net.minecraft.client.Minecraft.getInstance().font.width(Component.literal(name).setStyle(clean.withFont(FontDescription.DEFAULT)));
        StringBuilder bg = new StringBuilder("[").append(JOIN);
        int n = w + 1;
        while (n > 0) {
            int k = Math.min(8, n);
            bg.append((char) ('a' + k - 1)).append(JOIN);
            n -= k;
        }
        int back = w;
        for (int bit = 7; bit >= 0; bit--) {
            while (back >= (1 << bit)) {
                bg.append((char) (0xE010 + bit));
                back -= 1 << bit;
            }
        }
        Style bgStyle = clean.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "pillbg_" + palette)))
                .withColor(ChatFormatting.WHITE).withoutShadow();
        return Component.empty()
                .append(Component.literal(bg.toString()).setStyle(bgStyle))
                .append(Component.literal(name).setStyle(clean.withFont(FontDescription.DEFAULT).withColor(ChatFormatting.WHITE)))
                .append(Component.literal("]").setStyle(bgStyle));
    }

    /** Space after a SkyBlock level like [5] so the name starts where it does after a three digit level. */
    private static Component levelPad(String level) {
        net.minecraft.client.gui.Font font = net.minecraft.client.Minecraft.getInstance().font;
        int pad = font.width("[999]") - font.width(level);
        if (pad <= 0) return null;
        StringBuilder sb = new StringBuilder();
        for (int bit = 7; bit >= 0; bit--) {
            while (pad >= (1 << bit)) {
                sb.append((char) (0xE020 + bit));
                pad -= 1 << bit;
            }
        }
        return Component.literal(sb.toString()).setStyle(Style.EMPTY.withFont(
                new FontDescription.Resource(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "space"))));
    }

    private static String channelPalette(String chan) {
        return switch (chan.equalsIgnoreCase("co-op") ? "Co-op" : chan.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + chan.substring(1).toLowerCase(java.util.Locale.ROOT)) {
            case "Party" -> "party";
            case "Guild" -> "guild";
            case "Officer" -> "officer";
            case "Co-op" -> "coop";
            case "Discord" -> "discord";
            default -> "friend";
        };
    }

    /**
     * VIP/VIP+ green, MVP/MVP+ blue, MVP++ gold, everything else red: YouTube and the staff rank, which Hypixel now
     * shows as one symbol in brackets (the "H" logo from the server resource pack) instead of OWNER, ADMIN, MOD, HELPER.
     * The plus signs may be replaced by other symbols, so only their number counts.
     */
    private static String rankPalette(String rank) {
        if (rank.startsWith("VIP")) return "green";
        if (rank.startsWith("MVP")) return rank.length() - 3 >= 2 ? "gold" : "blue";
        return "red";
    }

    private static String colorPalette(TextColor color) {
        if (color == null) return "gray";
        int rgb = color.getValue() & 0xFFFFFF;
        if (rgb == 0x55FF55 || rgb == 0x00AA00) return "green";
        if (rgb == 0x55FFFF || rgb == 0x00AAAA || rgb == 0x5555FF) return "blue";
        if (rgb == 0xFFAA00) return "gold";
        if (rgb == 0xFF5555 || rgb == 0xAA0000) return "red";
        return "gray";
    }

    private static Style styleAt(List<Seg> segs, int index) {
        int pos = 0;
        for (Seg s : segs) {
            if (index < pos + s.text.length()) return s.style;
            pos += s.text.length();
        }
        return Style.EMPTY;
    }

    /** From this index on, gray text (messages of players without rank) is drawn white; -1 = off. */
    private static int whiteFrom = -1;

    private static MutableComponent rebuild(List<Seg> segs, List<Rep> reps) {
        // zero-length inserts (the space after the level) before a removal at the same place (the hidden emblem)
        reps.sort((x, y) -> x.start != y.start ? Integer.compare(x.start, y.start) : Integer.compare(x.end - x.start, y.end - y.start));
        MutableComponent out = Component.empty();
        int pos = 0;
        for (Rep r : reps) {
            if (r.start < pos) continue;
            emit(out, segs, pos, r.start);
            out.append(r.with);
            pos = r.end;
        }
        emit(out, segs, pos, Integer.MAX_VALUE);
        return out;
    }

    private static void emit(MutableComponent out, List<Seg> segs, int from, int to) {
        int pos = 0;
        for (Seg s : segs) {
            int a = Math.max(from, pos), b = Math.min(to, pos + s.text.length());
            if (a < b) {
                if (whiteFrom >= 0 && b > whiteFrom && s.style.getColor() != null && (s.style.getColor().getValue() & 0xFFFFFF) == 0xAAAAAA) {
                    int split = Math.max(a, whiteFrom);
                    if (split > a) out.append(Component.literal(s.text.substring(a - pos, split - pos)).setStyle(s.style));
                    out.append(Component.literal(s.text.substring(split - pos, b - pos)).setStyle(s.style.withColor(ChatFormatting.WHITE)));
                } else {
                    out.append(Component.literal(s.text.substring(a - pos, b - pos)).setStyle(s.style));
                }
            }
            pos += s.text.length();
        }
    }

    /** Flattens the component into styled strings and resolves legacy section-sign color codes inside the text. */
    private static List<Seg> flatten(Component message) {
        List<Seg> out = new ArrayList<>();
        message.visitUnbounded((style, text) -> {
            if (text.indexOf('§') < 0) {
                if (!text.isEmpty()) out.add(new Seg(text, style));
                return Optional.empty();
            }
            Style cur = style;
            StringBuilder buf = new StringBuilder();
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (c == '§' && i + 1 < text.length()) {
                    ChatFormatting f = ChatFormatting.getByCode(text.charAt(i + 1));
                    if (f != null) {
                        if (buf.length() > 0) { out.add(new Seg(buf.toString(), cur)); buf.setLength(0); }
                        cur = f == ChatFormatting.RESET ? style : cur.applyLegacyFormat(f);
                        i++;
                        continue;
                    }
                }
                buf.append(c);
            }
            if (buf.length() > 0) out.add(new Seg(buf.toString(), cur));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }
}
