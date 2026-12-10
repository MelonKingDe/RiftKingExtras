package de.example.riftkingextras;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.example.riftkingextras.mixin.MinecraftUserAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Renews an expired Minecraft session while the game keeps running.
 * <p>
 * You sign in once with Microsoft's device login in your own browser (microsoft.com/link + a code); MelonClient never
 * sees your password. From that login it gets a new Minecraft token for the same account and swaps it in. The tokens
 * only live in memory for this game session - nothing is written to disk or to the log. While the game stays open the
 * login is refreshed by itself, so you only have to sign in once per game start.
 */
public final class SessionRenew {
    private SessionRenew() {}

    /** Azure app used for the device login (Prism Launcher's public client id, approved for Minecraft). */
    static final String DEFAULT_CLIENT_ID = "c36a9fb6-4f2a-41ff-90bd-ae7cc92031eb";

    enum State { IDLE, WAITING, WORKING, DONE, FAILED }

    static volatile State state = State.IDLE;
    static volatile String userCode = "", verifyUri = "https://www.microsoft.com/link", status = "";
    static volatile boolean expired = false;
    private static volatile String msRefresh = null; // memory only
    private static volatile long mcExpiresAt = 0, lastCheck = 0;
    private static volatile boolean notified = false, cancel = false;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private static String clientId() {
        String c = FunConfig.c.sessionClientId;
        return c == null || c.isBlank() ? DEFAULT_CLIENT_ID : c.trim();
    }

    // ------------------------------------------------------------------ hooks

    static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof DisconnectedScreen)) return;
            String why = screen.getNarrationMessage().getString().toLowerCase(Locale.ROOT);
            boolean auth = expired || why.contains("session") || why.contains("log in") || why.contains("authenticat") || why.contains("multiplayer is disabled");
            if (!auth) return;
            Screens.getWidgets(screen).add(Button.builder(Component.literal("Renew session (no restart)"), b -> open(screen))
                    .bounds(w / 2 - 100, 8, 200, 20).build());
        });
    }

    static void tick(Minecraft mc) {
        if (!FunConfig.c.sessionCheck) return;
        long now = System.currentTimeMillis();
        // a renewed token runs out after a day: refresh it in time by itself
        if (msRefresh != null && mcExpiresAt > 0 && now > mcExpiresAt - 30 * 60_000L && state != State.WORKING) refreshSilently();
        if (now - lastCheck > 20 * 60_000L) {
            lastCheck = now;
            Thread t = new Thread(SessionRenew::check, "MelonClient-session-check");
            t.setDaemon(true);
            t.start();
        }
        if (expired && !notified && mc.player != null) {
            notified = true;
            if (msRefresh != null) refreshSilently();
            else ChatOut.send(Component.literal("§a[Melon] §cYour Minecraft session has expired §7- you can't join servers until it's renewed. ")
                    .append(Component.literal("§a§n[Renew now]").withStyle(s -> s.withClickEvent(new ClickEvent.RunCommand("/mc relogin"))
                            .withHoverEvent(new HoverEvent.ShowText(Component.literal("Sign in with Microsoft in your browser - no restart"))))));
        }
    }

    /** Asks Mojang whether the current token still works (401 = expired). */
    static void check() {
        try {
            String token = Minecraft.getInstance().getUser().getAccessToken();
            if (token == null || token.length() < 20) return;
            HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile"))
                    .timeout(Duration.ofSeconds(15)).header("Authorization", "Bearer " + token).GET().build(), HttpResponse.BodyHandlers.ofString());
            boolean was = expired;
            expired = r.statusCode() == 401;
            if (expired && !was) notified = false;
        } catch (Exception ignored) {
            // offline: no verdict
        }
    }

    static void open(Screen parent) {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setScreen(new SessionScreen(parent));
        if (state != State.WAITING && state != State.WORKING) {
            if (msRefresh != null) refreshSilently();
            else startLogin();
        }
    }

    // ------------------------------------------------------------------ the login

    private static String form(Map<String, String> m) {
        return m.entrySet().stream().map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8)).collect(Collectors.joining("&"));
    }

    private static JsonObject postForm(String url, Map<String, String> body) throws Exception {
        HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form(body))).build(),
                HttpResponse.BodyHandlers.ofString());
        JsonObject o = r.body().isBlank() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
        o.addProperty("_status", r.statusCode());
        return o;
    }

    private static JsonObject postJson(String url, JsonObject body) throws Exception {
        HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json").header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.ofString());
        JsonObject o = r.body().isBlank() ? new JsonObject() : JsonParser.parseString(r.body()).getAsJsonObject();
        o.addProperty("_status", r.statusCode());
        return o;
    }

    static void startLogin() {
        cancel = false;
        state = State.WORKING;
        status = "Contacting Microsoft...";
        Thread t = new Thread(() -> {
            try {
                JsonObject dc = postForm("https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode",
                        Map.of("client_id", clientId(), "scope", "XboxLive.signin offline_access"));
                if (!dc.has("user_code")) throw new IllegalStateException("Microsoft did not give a code (" + dc.get("_status") + ")");
                userCode = dc.get("user_code").getAsString();
                verifyUri = dc.has("verification_uri") ? dc.get("verification_uri").getAsString() : "https://www.microsoft.com/link";
                int interval = dc.has("interval") ? dc.get("interval").getAsInt() : 5;
                long until = System.currentTimeMillis() + (dc.has("expires_in") ? dc.get("expires_in").getAsInt() : 900) * 1000L;
                state = State.WAITING;
                status = "Waiting for you to sign in...";
                Minecraft.getInstance().execute(() -> {
                    Minecraft.getInstance().keyboardHandler.setClipboard(userCode);
                    try {
                        net.minecraft.util.Util.getPlatform().openUri(URI.create(verifyUri));
                    } catch (Throwable ignored) {
                    }
                });
                String device = dc.get("device_code").getAsString();
                while (!cancel && System.currentTimeMillis() < until) {
                    Thread.sleep(interval * 1000L);
                    JsonObject tok = postForm("https://login.microsoftonline.com/consumers/oauth2/v2.0/token",
                            Map.of("client_id", clientId(), "grant_type", "urn:ietf:params:oauth:grant-type:device_code", "device_code", device));
                    if (tok.has("access_token")) {
                        state = State.WORKING;
                        status = "Signed in - getting a new Minecraft session...";
                        if (tok.has("refresh_token")) msRefresh = tok.get("refresh_token").getAsString();
                        finish(tok.get("access_token").getAsString());
                        return;
                    }
                    String err = tok.has("error") ? tok.get("error").getAsString() : "";
                    if (err.equals("slow_down")) interval += 5;
                    else if (!err.equals("authorization_pending")) throw new IllegalStateException(err.isEmpty() ? "login failed" : err.replace('_', ' '));
                }
                fail(cancel ? "Cancelled." : "The code expired - try again.");
            } catch (Exception e) {
                fail(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            }
        }, "MelonClient-login");
        t.setDaemon(true);
        t.start();
    }

    static void cancel() {
        cancel = true;
        if (state == State.WAITING) state = State.IDLE;
    }

    static void refreshSilently() {
        if (msRefresh == null) return;
        state = State.WORKING;
        status = "Refreshing your session...";
        Thread t = new Thread(() -> {
            try {
                JsonObject tok = postForm("https://login.microsoftonline.com/consumers/oauth2/v2.0/token", Map.of("client_id", clientId(),
                        "grant_type", "refresh_token", "refresh_token", msRefresh, "scope", "XboxLive.signin offline_access"));
                if (!tok.has("access_token")) {
                    msRefresh = null;
                    fail("The saved login ran out - sign in again with /mc relogin.");
                    return;
                }
                if (tok.has("refresh_token")) msRefresh = tok.get("refresh_token").getAsString();
                finish(tok.get("access_token").getAsString());
            } catch (Exception e) {
                fail(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            }
        }, "MelonClient-refresh");
        t.setDaemon(true);
        t.start();
    }

    private static void finish(String msAccess) throws Exception {
        // Xbox Live
        JsonObject p = new JsonObject();
        p.addProperty("AuthMethod", "RPS");
        p.addProperty("SiteName", "user.auth.xboxlive.com");
        p.addProperty("RpsTicket", "d=" + msAccess);
        JsonObject xblReq = new JsonObject();
        xblReq.add("Properties", p);
        xblReq.addProperty("RelyingParty", "http://auth.xboxlive.com");
        xblReq.addProperty("TokenType", "JWT");
        JsonObject xbl = postJson("https://user.auth.xboxlive.com/user/authenticate", xblReq);
        if (!xbl.has("Token")) throw new IllegalStateException("Xbox Live sign-in failed (" + xbl.get("_status") + ")");
        // XSTS for Minecraft
        JsonObject xp = new JsonObject();
        xp.addProperty("SandboxId", "RETAIL");
        JsonArray ut = new JsonArray();
        ut.add(xbl.get("Token").getAsString());
        xp.add("UserTokens", ut);
        JsonObject xstsReq = new JsonObject();
        xstsReq.add("Properties", xp);
        xstsReq.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
        xstsReq.addProperty("TokenType", "JWT");
        JsonObject xsts = postJson("https://xsts.auth.xboxlive.com/xsts/authorize", xstsReq);
        if (!xsts.has("Token")) {
            long code = xsts.has("XErr") ? xsts.get("XErr").getAsLong() : 0;
            throw new IllegalStateException(code == 2148916233L ? "This Microsoft account has no Xbox profile." : code == 2148916238L
                    ? "Child account: it has to be added to a family first." : "Xbox sign-in was refused (" + xsts.get("_status") + ")");
        }
        String uhs = xsts.getAsJsonObject("DisplayClaims").getAsJsonArray("xui").get(0).getAsJsonObject().get("uhs").getAsString();
        // Minecraft
        JsonObject mcReq = new JsonObject();
        mcReq.addProperty("identityToken", "XBL3.0 x=" + uhs + ";" + xsts.get("Token").getAsString());
        JsonObject mcTok = postJson("https://api.minecraftservices.com/authentication/login_with_xbox", mcReq);
        if (!mcTok.has("access_token")) throw new IllegalStateException("Minecraft sign-in failed (" + mcTok.get("_status") + ")");
        String token = mcTok.get("access_token").getAsString();
        int expiresIn = mcTok.has("expires_in") ? mcTok.get("expires_in").getAsInt() : 86400;
        // which profile is it?
        HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile"))
                .timeout(Duration.ofSeconds(15)).header("Authorization", "Bearer " + token).GET().build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) throw new IllegalStateException("This account does not own Minecraft Java Edition.");
        JsonObject prof = JsonParser.parseString(r.body()).getAsJsonObject();
        String id = prof.get("id").getAsString().replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5");
        String name = prof.get("name").getAsString();
        UUID uuid = UUID.fromString(id);
        Minecraft mc = Minecraft.getInstance();
        User old = mc.getUser();
        if (!uuid.equals(old.getProfileId())) {
            msRefresh = null;
            fail("You signed in as " + name + ", but the game runs as " + old.getName() + ". Please sign in with that account.");
            return;
        }
        mcExpiresAt = System.currentTimeMillis() + expiresIn * 1000L;
        mc.execute(() -> {
            ((MinecraftUserAccessor) mc).riftkingextras$setUser(new User(name, uuid, token, old.getXuid(), old.getClientId()));
            expired = false;
            notified = false;
            state = State.DONE;
            status = "Session renewed for " + name + ". You can join servers again.";
            ChatOut.send(Component.literal("§a[Melon] §7Session renewed - no restart needed."));
        });
    }

    private static void fail(String why) {
        state = State.FAILED;
        status = why;
    }

    // ------------------------------------------------------------------ the screen

    static final class SessionScreen extends Screen {
        private final Screen parent;

        SessionScreen(Screen parent) {
            super(Component.literal("Renew session"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            int cx = this.width / 2, y = this.height / 2 + 30;
            addRenderableWidget(Button.builder(Component.literal("Open microsoft.com/link"), b -> {
                try {
                    net.minecraft.util.Util.getPlatform().openUri(URI.create(verifyUri));
                } catch (Throwable ignored) {
                }
            }).bounds(cx - 155, y, 150, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Copy code"), b -> this.minecraft.keyboardHandler.setClipboard(userCode))
                    .bounds(cx + 5, y, 150, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Try again"), b -> { msRefresh = null; startLogin(); })
                    .bounds(cx - 155, y + 24, 150, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Join Hypixel"), b -> ServerJoin.joinHypixel(this.minecraft, parent))
                    .bounds(cx + 5, y + 24, 150, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).bounds(cx - 100, y + 54, 200, 20).build());
        }

        @Override
        public void onClose() {
            if (state == State.WAITING) cancel();
            this.minecraft.gui.setScreen(parent);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float d) {
            super.extractRenderState(g, mx, my, d);
            int cx = this.width / 2, y = this.height / 2 - 80;
            g.text(this.font, "Renew Minecraft session", cx - this.font.width("Renew Minecraft session") / 2, y, Theme.accent(), true);
            if (state == State.WAITING) {
                String a = "1. Open microsoft.com/link (it opened in your browser)";
                String b = "2. Enter this code and sign in with your Minecraft account:";
                g.text(this.font, a, cx - this.font.width(a) / 2, y + 18, 0xFFE0E0E0, false);
                g.text(this.font, b, cx - this.font.width(b) / 2, y + 30, 0xFFE0E0E0, false);
                var pose = g.pose();
                pose.pushMatrix();
                pose.translate(cx, y + 50);
                pose.scale(3, 3);
                g.text(this.font, userCode, -this.font.width(userCode) / 2, 0, 0xFFFFD84A, true);
                pose.popMatrix();
                String c = "(the code is already copied)";
                g.text(this.font, c, cx - this.font.width(c) / 2, y + 82, 0xFF808080, false);
            } else {
                int col = state == State.DONE ? 0xFF2BD67B : state == State.FAILED ? 0xFFFF5A6E : 0xFFE0E0E0;
                g.text(this.font, status, cx - this.font.width(status) / 2, y + 40, col, false);
            }
            String note = "Your password is only typed on Microsoft's page. The new login stays in memory until you close the game.";
            g.text(this.font, note, cx - this.font.width(note) / 2, this.height - 20, 0xFF707070, false);
        }
    }
}
