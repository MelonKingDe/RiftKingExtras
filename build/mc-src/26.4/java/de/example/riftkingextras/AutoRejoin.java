package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Locale;

/**
 * Auto rejoin (like the Auto Skyblock Rejoin mod): when Hypixel throws you out of SkyBlock into a lobby or into Limbo,
 * it goes back with /lobby and /play skyblock and then warps to the Garden (or your island). When you get disconnected,
 * it reconnects to Hypixel after a delay. It only acts when you were on SkyBlock before and did not leave on purpose
 * (/lobby, /l, /limbo, /play of another game, or leaving the server yourself).
 * Note: automatic reconnecting and rejoining is a grey area of the Hypixel rules.
 */
final class AutoRejoin {
    private enum Phase { IDLE, WAIT_LOBBY, WAIT_PLAY, WAIT_SKYBLOCK, WAIT_WARP, WAIT_ARRIVAL }

    private static boolean wasInSkyBlock = false;  // you were on SkyBlock and did not leave on purpose
    private static boolean inLimbo = false;
    private static boolean rejoining = false;      // the mod brought you back: warp and sound afterwards
    private static boolean sendingOwn = false;     // our own commands must not count as "left on purpose"
    private static Phase phase = Phase.IDLE;
    private static long phaseUntil = 0;            // when the current wait is over
    private static int ticks = 0;
    private static int warpTries = 0;              // warps sent by the rejoin; it gives up after MAX_WARPS
    private static final int MAX_WARPS = 3;
    private static boolean arrivedByChat = false;  // Hypixel said you are already there
    private static long offSince = 0;              // since when you are really outside SkyBlock (lobby or Limbo)
    private static final long OFF_CONFIRM_MS = 6_000L; // warps and server switches are shorter than this

    // reconnect
    private static String lastIp = null;
    private static ServerData lastServer = null;
    private static long reconnectAt = 0;
    private static boolean reconnectCancelled = false; // the player pressed "Cancel reconnect"
    private static String status = "";
    private static long statusUntil = 0;           // > 0: a one-time message that disappears at this time

    private AutoRejoin() {}

    // ------------------------------------------------------------------ events

    /** Chat lines: Limbo is only visible in the chat. */
    static void onChat(String text) {
        String t = text.toLowerCase(Locale.ROOT);
        if ((phase == Phase.WAIT_ARRIVAL || phase == Phase.WAIT_WARP)
                && (t.contains("you are already") || t.contains("already on this island") || t.contains("already in"))) {
            arrivedByChat = true;
        }
        if (t.contains("you were spawned in limbo") || t.contains("/limbo for more information")
                || t.contains("you are afk. move around to return from afk")) {
            inLimbo = true;
        }
    }

    /** Commands you type: leaving SkyBlock on purpose stops the rejoin until you are back on SkyBlock. */
    static void onCommand(String command) {
        if (sendingOwn) return;
        String c = command.trim().toLowerCase(Locale.ROOT);
        String first = c.split(" ")[0];
        boolean leave = first.equals("lobby") || first.equals("l") || first.equals("limbo") || first.equals("leave")
                || (first.equals("play") && !c.contains("skyblock") && !c.equals("play sb"));
        if (leave) {
            wasInSkyBlock = false;
            rejoining = false;
            phase = Phase.IDLE;
            status = "";
        }
        // you warp somewhere yourself: a pending warp of the rejoin is cancelled
        boolean ownWarp = first.equals("warp") || first.equals("is") || first.equals("hub") || first.equals("visit")
                || first.equals("garden") || first.equals("home") || first.equals("warpforge");
        if (ownWarp && (phase == Phase.WAIT_WARP || phase == Phase.WAIT_ARRIVAL || rejoining)) {
            rejoining = false;
            phase = Phase.IDLE;
            status = "";
        }
    }

    private static void command(Minecraft mc, String command) {
        if (mc.player == null) return;
        sendingOwn = true;
        try {
            mc.player.connection.sendCommand(command);
        } finally {
            sendingOwn = false;
        }
    }

    private static void sound(Minecraft mc) {
        if (!RkeConfig.rejoinSound) return;
        try {
            mc.getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.PLAYER_LEVELUP, 1.0f));
        } catch (RuntimeException ignored) {
            // no sound then
        }
    }

    // ------------------------------------------------------------------ every tick

    static void tick(Minecraft mc) {
        tickReconnect(mc);
        if (++ticks % 10 != 0) return; // twice a second is enough
        if (!RkeConfig.rejoinEnabled || mc.player == null || mc.level == null || !onHypixel(mc)) {
            phase = Phase.IDLE;
            return;
        }
        long now = System.currentTimeMillis();
        ScoreboardReader.Board board = null;
        try {
            board = ScoreboardReader.read(mc);
        } catch (RuntimeException ignored) {
            // treated as no scoreboard
        }
        boolean inSkyBlock = board != null && board.title().getString().toUpperCase(Locale.ROOT).contains("SKYBLOCK");
        if (board != null) inLimbo = false; // Limbo has no scoreboard

        if (inSkyBlock) {
            offSince = 0;
            if (!wasInSkyBlock) wasInSkyBlock = true;
            if (phase == Phase.WAIT_SKYBLOCK || phase == Phase.WAIT_LOBBY || phase == Phase.WAIT_PLAY) {
                sound(mc); // back on SkyBlock
                phase = Phase.IDLE;
                status = "";
            }
            if (rejoining) handleWarp(mc, board, now);
            return;
        }

        // not on SkyBlock
        if (!wasInSkyBlock) return;
        // while warping or switching servers there is briefly no scoreboard: only a real lobby (a scoreboard of
        // another game) or Limbo counts, and only when it lasts a few seconds
        boolean reallyOff = inLimbo || board != null;
        if (!reallyOff) {
            if (phase == Phase.IDLE || phase == Phase.WAIT_WARP || phase == Phase.WAIT_ARRIVAL) offSince = 0;
            return;
        }
        if (offSince == 0) offSince = now;
        if (now - offSince < OFF_CONFIRM_MS && (phase == Phase.IDLE || phase == Phase.WAIT_WARP || phase == Phase.WAIT_ARRIVAL)) return;
        switch (phase) {
            case IDLE, WAIT_WARP, WAIT_ARRIVAL -> {
                rejoining = true;
                warpTries = 0;
                arrivedByChat = false;
                phase = inLimbo ? Phase.WAIT_LOBBY : Phase.WAIT_PLAY;
                phaseUntil = now + RkeConfig.rejoinSkyblockDelay * 1000L;
            }
            case WAIT_LOBBY -> {
                if (now >= phaseUntil) {
                    command(mc, "lobby");
                    phase = Phase.WAIT_PLAY;
                    phaseUntil = now + RkeConfig.rejoinLobbyDelay * 1000L;
                }
            }
            case WAIT_PLAY -> {
                if (now >= phaseUntil) {
                    command(mc, "play skyblock");
                    phase = Phase.WAIT_SKYBLOCK;
                    phaseUntil = now + 30_000L; // try again if it did not work after 30 seconds
                }
            }
            case WAIT_SKYBLOCK -> {
                if (now >= phaseUntil) {
                    phase = inLimbo ? Phase.WAIT_LOBBY : Phase.WAIT_PLAY;
                    phaseUntil = now + RkeConfig.rejoinLobbyDelay * 1000L;
                }
            }
        }
        long left = Math.max(0, (phaseUntil - now + 999) / 1000);
        statusUntil = 0;
        status = switch (phase) {
            case WAIT_LOBBY -> "In Limbo: /lobby in " + left + "s";
            case WAIT_PLAY -> "Rejoining SkyBlock in " + left + "s";
            case WAIT_SKYBLOCK -> "Joining SkyBlock...";
            default -> "";
        };
    }

    /** After the rejoin: warp to the destination when you are somewhere else. */
    private static void handleWarp(Minecraft mc, ScoreboardReader.Board board, long now) {
        int destination = RkeConfig.rejoinDestination; // 0 = stay in the hub, 1 = Garden, 2 = your island
        if (destination == 0 || atDestination(board, destination)) {
            rejoining = false;
            phase = Phase.IDLE;
            status = "";
            warpTries = 0;
            arrivedByChat = false;
            return;
        }
        if (warpTries >= MAX_WARPS && phase != Phase.WAIT_ARRIVAL) { // no endless warp loop
            rejoining = false;
            phase = Phase.IDLE;
            warpTries = 0;
            tempStatus("Could not warp to " + (destination == 1 ? "the Garden" : "your island") + " - stopped");
            return;
        }
        if (phase != Phase.WAIT_WARP && phase != Phase.WAIT_ARRIVAL) {
            phase = Phase.WAIT_WARP;
            phaseUntil = now + RkeConfig.rejoinWarpDelay * 1000L;
        }
        if (phase == Phase.WAIT_WARP && now >= phaseUntil) {
            command(mc, destination == 1 ? "warp garden" : "is");
            warpTries++;
            phase = Phase.WAIT_ARRIVAL;
            phaseUntil = now + 20_000L;
        } else if (phase == Phase.WAIT_ARRIVAL && now >= phaseUntil) {
            phase = Phase.WAIT_WARP; // did not arrive: warp again
            phaseUntil = now + RkeConfig.rejoinWarpDelay * 1000L;
        }
        long left = Math.max(0, (phaseUntil - now + 999) / 1000);
        if (statusUntil > 0) return; // a message like "could not warp" stays visible
        status = phase == Phase.WAIT_WARP ? "Warping to " + (destination == 1 ? "the Garden" : "your island") + " in " + left + "s" : "Warping...";
    }

    private static boolean atDestination(ScoreboardReader.Board board, int destination) {
        if (arrivedByChat) return true;
        for (Component line : board.lines()) {
            String s = ScoreboardModel.letters(line);
            if (destination == 1 && (s.contains("The Garden") || s.contains("Plot -"))) return true;
            if (destination == 2 && s.contains("Your Island")) return true;
        }
        return false;
    }

    static boolean onHypixel(Minecraft mc) {
        ServerData server = mc.getCurrentServer();
        return server != null && server.ip != null && server.ip.toLowerCase(Locale.ROOT).contains("hypixel");
    }

    // ------------------------------------------------------------------ reconnect

    private static void tickReconnect(Minecraft mc) {
        ServerData current = mc.getCurrentServer();
        if (current != null && mc.player != null) {
            lastServer = current;
            lastIp = current.ip;
            reconnectAt = 0;
            reconnectCancelled = false;
            return;
        }
        Screen screen = mc.gui.screen();
        if (screen instanceof DisconnectedScreen || screen instanceof RkeDisconnectScreen) {
            if (!RkeConfig.rejoinReconnect || reconnectCancelled || lastIp == null || !lastIp.toLowerCase(Locale.ROOT).contains("hypixel")) return;
            if (screen instanceof DisconnectedScreen disconnected && banned(disconnected)) return;
            if (screen instanceof RkeDisconnectScreen rke && isBanReason(rke.reasonText())) return;
            long now = System.currentTimeMillis();
            if (reconnectAt == 0) reconnectAt = now + RkeConfig.rejoinReconnectDelay * 1000L;
            if (now >= reconnectAt) {
                reconnectAt = 0;
                connect(mc);
            }
        } else if (screen instanceof TitleScreen || (screen != null && screen.getClass().getSimpleName().contains("JoinMultiplayer"))) {
            // you left the server yourself: no rejoin until you are on SkyBlock again
            wasInSkyBlock = false;
            rejoining = false;
            reconnectAt = 0;
        }
    }

    private static boolean isBanReason(String text) {
        String lower = text == null ? "" : text.toLowerCase(Locale.ROOT);
        return lower.contains("banned") || lower.contains("ban id") || isAuthReason(lower);
    }

    /** Login problems (expired session): reconnecting can't help, the launcher has to renew the session first. */
    static boolean isAuthReason(String text) {
        String lower = text == null ? "" : text.toLowerCase(Locale.ROOT);
        return lower.contains("invalid session") || lower.contains("failed to log in") || lower.contains("failed to login")
                || lower.contains("authenticat") || lower.contains("session") && lower.contains("expired") || lower.contains("multiplayer is disabled");
    }

    /** True if a vanilla disconnect screen is about a login problem (any text field of it). */
    static boolean authProblem(DisconnectedScreen screen) {
        try {
            Component reason = RkeDisconnectScreen.reasonOf(screen);
            if (isAuthReason(reason.getString())) return true;
            if (reason.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                    && tc.getKey().toLowerCase(Locale.ROOT).contains("loginfailed")) return true;
        } catch (RuntimeException ignored) {
        }
        try {
            if (isAuthReason(screen.getTitle().getString())) return true;
        } catch (RuntimeException ignored) {
        }
        for (Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    Object value = f.get(screen);
                    String text = value instanceof Component comp ? comp.getString() : value == null ? "" : value.toString();
                    if (isAuthReason(text) || text.toLowerCase(Locale.ROOT).contains("loginfailed")) return true;
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // next field
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ for the RKE disconnect screen

    /** True while an automatic reconnect is counting down. */
    static boolean reconnectPending() {
        return RkeConfig.rejoinReconnect && !reconnectCancelled && reconnectAt > 0
                && lastIp != null && lastIp.toLowerCase(Locale.ROOT).contains("hypixel");
    }

    static long millisLeft() {
        return Math.max(0, reconnectAt - System.currentTimeMillis());
    }

    static int secondsLeft() {
        return (int) ((millisLeft() + 999) / 1000);
    }

    static void cancelReconnect() {
        reconnectCancelled = true;
        reconnectAt = 0;
    }

    /** Rejoin the last server right now (any server, not only Hypixel). */
    static void reconnectNow(Minecraft mc) {
        if (lastIp == null) {
            tempStatus("No server to rejoin");
            return;
        }
        reconnectAt = 0;
        connect(mc);
    }

    static String lastServerName() {
        if (lastServer != null && lastServer.name != null && !lastServer.name.isBlank()) return lastServer.name;
        return lastIp == null ? "" : lastIp;
    }

    /** True if the disconnect reason talks about a ban (then reconnecting is pointless). */
    private static boolean banned(DisconnectedScreen screen) {
        for (Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    Object value = f.get(screen);
                    String text = value instanceof Component comp ? comp.getString() : value == null ? "" : value.toString();
                    String lower = text.toLowerCase(Locale.ROOT);
                    if (lower.contains("banned") || lower.contains("ban id") || isAuthReason(lower)) return true;
                } catch (ReflectiveOperationException | RuntimeException ignored) {
                    // next field
                }
            }
        }
        return false;
    }

    /** A message that only stays a few seconds (reconnect results). */
    private static void tempStatus(String text) {
        status = text;
        statusUntil = System.currentTimeMillis() + 6000;
    }

    /** Connects to the last server again. */
    private static void connect(Minecraft mc) {
        String problem = ServerJoin.connect(mc, new TitleScreen(), lastIp, lastServer);
        tempStatus(problem == null ? "Reconnecting..." : "Reconnect failed: " + problem);
    }

    // ------------------------------------------------------------------ countdown on the screen

    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (statusUntil > 0 && System.currentTimeMillis() > statusUntil) {
            status = "";
            statusUntil = 0;
        }
        if (!RkeConfig.rejoinEnabled || status.isEmpty() || mc.player == null) return;
        Font font = mc.font;
        int w = font.width(status) + 16;
        int x = (mc.getWindow().getGuiScaledWidth() - w) / 2, y = 30;
        TrackerHud.rrect(g, x, y, x + w, y + 14, 0xCC0E0E14);
        TrackerHud.border(g, x, y, x + w, y + 14, 0x66B060FF);
        g.text(font, status, x + 8, y + 3, 0xFFFFFFFF, false);
    }
}
