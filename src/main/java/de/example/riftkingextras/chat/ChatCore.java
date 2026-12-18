package de.example.riftkingextras.chat;

import com.google.common.collect.MapMaker;
import de.example.riftkingextras.mixin.ChatComponentAccessor;
import de.example.riftkingextras.StylizedChat;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.contents.objects.PlayerSprite;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * What happens to a chat message before it is added to the chat window: highlight rules (hide, sound), stylized
 * badges, stacking of duplicates, the player head, and the unread counters of the tabs.
 */
public final class ChatCore {
    private ChatCore() {}

    private static boolean reentrant = false;
    /** Goes up whenever the messages in the chat change (for caches like the tab windows). */
    public static int version = 0;
    private static final ChatSettings.Rule MY_NAME = new ChatSettings.Rule("MY_NAME", "");
    /** True while a message is being added (not while the chat is rebuilt). */
    public static boolean adding = false;
    /** True while the HUD clears the chat because you leave a world or server. */
    public static boolean disconnecting = false;

    private static GuiMessage lastMsg;
    private static String lastPlain = "";
    private static int lastCount = 1;
    private static long lastSound = 0;

    private static final Map<GuiMessage, Integer> HIGHLIGHT = new MapMaker().weakKeys().makeMap();

    /** Returns true when the original call must be cancelled (the message was handled or hidden). */
    public static boolean onAdd(ChatComponentAccessor chat, Component message, MessageSignature sig, GuiMessageSource source, GuiMessageTag tag) {
        if (reentrant || message == null) return false;
        ChatSettings.Data d = ChatSettings.d;
        String plain = ChatText.plain(message);
        String sender = StylizedChat.senderOf(plain, ChatCore::inTabList);

        if (d.highlights) {
            boolean sound = false;
            for (ChatSettings.Highlight h : d.highlightRules) {
                if (!h.enabled || !ChatText.matches(h.rule, plain, sender)) continue;
                if (h.hide) return true;
                sound |= h.sound;
            }
            if (sound && System.currentTimeMillis() - lastSound > 300) {
                lastSound = System.currentTimeMillis();
                try {
                    Minecraft.getInstance().getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4f));
                } catch (Throwable ignored) {
                }
            }
        }

        boolean dup = false;
        if (d.stackDuplicates && lastMsg != null && !plain.isBlank() && plain.equals(lastPlain)) {
            List<GuiMessage> all = chat.rke$all();
            if (!all.isEmpty() && all.get(0) == lastMsg) {
                all.remove(0);
                // only the lines of that one message go, instead of rebuilding the whole (long) chat history
                List<GuiMessage.Line> lines = chat.rke$trimmed();
                while (!lines.isEmpty() && lines.get(0).parent() == lastMsg) lines.remove(0);
                lastCount++;
                dup = true;
            }
        }
        if (!dup) lastCount = 1;
        Component c = build(message, sender, lastCount);
        ChatText.remember(c, message, plain, sender, lastCount);

        reentrant = true;
        adding = true;
        try {
            chat.rke$add(c, sig, source, tag);
        } finally {
            reentrant = false;
            adding = false;
        }
        List<GuiMessage> all = chat.rke$all();
        lastMsg = all.isEmpty() ? null : all.get(0);
        version++;
        lastPlain = plain;

        if (d.splitChat) {
            boolean mention = ChatText.matches(MY_NAME, plain, sender);
            for (int i = 0; i < d.tabs.size(); i++) {
                ChatSettings.Tab t = d.tabs.get(i);
                if (i != d.activeTab && ChatText.matchesTab(t, plain, sender)) {
                    t.unread++;
                    if (mention) t.mentioned = true;
                }
            }
        }
        return true;
    }

    /** The message as shown: badges, counter and head, with the current settings. */
    private static Component build(Component original, String sender, int count) {
        Component c = StylizedChat.process(original);
        if (count > 1) c = Component.empty().append(c).append(Component.literal(" (x" + count + ")").withStyle(ChatFormatting.GRAY));
        if (ChatSettings.d.chatHeads && sender != null) {
            try {
                c = Component.empty().append(Component.object(new PlayerSprite(profile(sender), true))).append(" ").append(c);
            } catch (Throwable ignored) {
            }
        }
        return c;
    }

    /** Builds every message in the chat again, so changed settings (heads, badges) apply to old messages too. */
    public static void rebuildAll() {
        ChatComponentAccessor chat = chat();
        if (chat == null) return;
        try {
            List<GuiMessage> all = chat.rke$all();
            for (int i = 0; i < all.size(); i++) {
                GuiMessage m = all.get(i);
                ChatText.Decor dc = ChatText.decor(m.content());
                Component original = dc != null ? dc.original() : m.content();
                String plain = dc != null ? dc.plain() : ChatText.plain(m);
                String sender = dc != null ? dc.sender() : StylizedChat.senderOf(plain, ChatCore::inTabList);
                int count = dc != null ? dc.count() : 1;
                Component c = build(original, sender, count);
                ChatText.remember(c, original, plain, sender, count);
                GuiMessage nm = new GuiMessage(m.addedTime(), c, m.signature(), m.source(), m.tag());
                if (m == lastMsg) lastMsg = nm;
                all.set(i, nm);
            }
            HIGHLIGHT.clear();
            chat.rke$refresh();
            version++;
        } catch (Throwable ignored) {
        }
    }

    private static boolean inTabList(String name) {
        try {
            return Minecraft.getInstance().getConnection() != null && Minecraft.getInstance().getConnection().getPlayerInfo(name) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    private static ResolvableProfile profile(String name) {
        try {
            PlayerInfo info = Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getPlayerInfo(name);
            if (info != null) return ResolvableProfile.createResolved(info.getProfile());
        } catch (Throwable ignored) {
        }
        return ResolvableProfile.createUnresolved(name);
    }

    /** The command a message typed now is sent with ("/pc" ...), or "" for the normal chat. */
    public static String sendCommand() {
        ChatSettings.Data d = ChatSettings.d;
        if (!d.splitChat || d.activeTab < 0 || d.activeTab >= d.tabs.size()) return "";
        String c = d.tabs.get(d.activeTab).sendCommand;
        return c == null ? "" : c.trim();
    }

    /** A message typed in the chat: sent to the chat of the open tab (party, guild, private, FC ...). */
    public static String routeMessage(String msg) {
        String cmd = sendCommand();
        if (cmd.isEmpty() || msg == null || msg.isBlank() || msg.startsWith("/")) return msg;
        if (!cmd.startsWith("/")) cmd = "/" + cmd;
        return cmd + " " + msg;
    }

    /** The highlight color of a message (0xRRGGBB) or -1. */
    public static int highlightColor(GuiMessage m) {
        if (m == null || !ChatSettings.d.highlights) return -1;
        return HIGHLIGHT.computeIfAbsent(m, k -> {
            String plain = ChatText.plain(k), sender = ChatText.sender(k);
            for (ChatSettings.Highlight h : ChatSettings.d.highlightRules) {
                if (h.enabled && !h.hide && h.color >= 0 && ChatText.matches(h.rule, plain, sender)) return h.color;
            }
            return -1;
        });
    }

    /** Call when the highlight rules changed. */
    public static void clearHighlightCache() {
        HIGHLIGHT.clear();
    }

    /** Whether the main chat window shows this message (active tab, search, own windows). */
    public static boolean visible(GuiMessage m) {
        ChatSettings.Data d = ChatSettings.d;
        String plain = null, sender = null;
        String q = ChatUi.searchQuery();
        if (d.search && !q.isEmpty()) {
            plain = ChatText.plain(m);
            if (!plain.toLowerCase(java.util.Locale.ROOT).contains(q.toLowerCase(java.util.Locale.ROOT))) return false;
        }
        if (!d.splitChat) return true;
        if (plain == null) plain = ChatText.plain(m);
        sender = ChatText.sender(m);
        if (d.activeTab >= 0 && d.activeTab < d.tabs.size()) return ChatText.matchesTab(d.tabs.get(d.activeTab), plain, sender);
        for (ChatSettings.Tab t : d.tabs) {
            if (t.hideFromMain && ChatText.matchesTab(t, plain, sender)) return false;  // with or without own window
        }
        return true;
    }

    public static ChatComponentAccessor chat() {
        try {
            return (ChatComponentAccessor) Minecraft.getInstance().gui.hud.getChat();
        } catch (Throwable t) {
            return null;
        }
    }

    /** Rebuilds the visible lines after a filter change. */
    public static void refresh() {
        ChatComponentAccessor c = chat();
        version++;
        if (c != null) {
            c.rke$refresh();
            try {
                Minecraft.getInstance().gui.hud.getChat().resetChatScroll();
            } catch (Throwable ignored) {
            }
        }
    }

    /** Removes one message from the chat. */
    public static void delete(GuiMessage m) {
        ChatComponentAccessor c = chat();
        if (c == null) return;
        c.rke$all().removeIf(x -> x == m);
        c.rke$refresh();
        version++;
    }
}
