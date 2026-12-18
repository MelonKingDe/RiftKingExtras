package de.example.riftkingextras;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Locale;

/**
 * Auto updater: looks at the newest GitHub release of RiftKingExtras. If it is newer, the jar is downloaded into
 * mods/.rke-update/ and swapped in when the game closes (the old jar is removed, the new one moved into mods). So the
 * update is active at the next start. If the swap does not work, the old version simply stays.
 */
public final class AutoUpdater {
    private static final String API = "https://api.github.com/repos/MelonKingDe/RiftKingExtras/releases/latest";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.ALWAYS).build();

    private static volatile String latest = null;     // newest version on GitHub
    private static volatile String downloaded = null; // version that is ready for the next start
    private static volatile String state = "";        // for the settings page
    private static volatile boolean running = false;
    private static volatile boolean told = false;
    private static boolean hookAdded = false;
    private static Path pendingJar, oldJar;

    private AutoUpdater() {}

    public static String state() {
        return state;
    }

    /** A short line for the main menu, or null. */
    public static String banner() {
        if (downloaded != null) return "Update v" + downloaded + " ready - active after a restart";
        if (latest != null && newer(latest, RiftKingExtrasClient.version())) return "Update v" + latest + " available";
        return null;
    }

    static void init() {
        if (MiscConfig.updateCheck) check(false);
    }

    /** In the world: tell once that an update is ready. */
    static void tick(Minecraft mc) {
        if (told || mc.player == null || (downloaded == null && latest == null)) return;
        if (downloaded != null) {
            told = true;
            ChatOut.send(Component.literal("[Melon] ").withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.literal("Update v" + downloaded + " downloaded - it is active after a restart.").withStyle(ChatFormatting.WHITE)));
        } else if (newer(latest, RiftKingExtrasClient.version()) && !MiscConfig.updateInstall) {
            told = true;
            ChatOut.send(Component.literal("[Melon] ").withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.literal("Update v" + latest + " is available (settings: Tools -> Auto updater).").withStyle(ChatFormatting.WHITE)));
        }
    }

    /** Checks GitHub (in the background); force = install even if automatic installing is off. */
    public static void check(boolean force) {
        if (running) return;
        running = true;
        state = "Checking...";
        Thread t = new Thread(() -> {
            try {
                JsonObject release = JsonParser.parseString(get(API)).getAsJsonObject();
                String tag = release.get("tag_name").getAsString();
                String version = tag.startsWith("v") ? tag.substring(1) : tag;
                latest = version;
                String current = RiftKingExtrasClient.version();
                if (!newer(version, current)) {
                    state = "Up to date (v" + current + ")";
                    return;
                }
                if (downloaded != null && downloaded.equals(version)) {
                    state = "v" + version + " ready - restart the game";
                    return;
                }
                if (!MiscConfig.updateInstall && !force) {
                    state = "v" + version + " available";
                    return;
                }
                // one jar per Minecraft version (MelonClient-4.9.5+26.3.jar); older releases have a single jar
                String mc = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft")
                        .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
                String url = null, name = null, anyUrl = null, anyName = null;
                boolean perVersion = false;
                for (JsonElement e : release.getAsJsonArray("assets")) {
                    JsonObject a = e.getAsJsonObject();
                    String n = a.get("name").getAsString();
                    if (!n.endsWith(".jar") || n.contains("-sources")) continue;
                    if (n.contains("+")) perVersion = true;
                    if (!mc.isEmpty() && n.endsWith("+" + mc + ".jar")) {
                        url = a.get("browser_download_url").getAsString();
                        name = n;
                    }
                    anyUrl = a.get("browser_download_url").getAsString();
                    anyName = n;
                }
                if (url == null && !perVersion) { url = anyUrl; name = anyName; }
                if (url == null) {
                    state = "v" + version + (perVersion ? " has no jar for Minecraft " + mc : " has no jar");
                    return;
                }
                install(url, name, version);
            } catch (Exception e) {
                state = "Check failed: " + e.getClass().getSimpleName();
            } finally {
                running = false;
            }
        }, "RKE updater");
        t.setDaemon(true);
        t.start();
    }

    private static void install(String url, String name, String version) throws Exception {
        Path current = ownJar();
        if (current == null) {
            state = "v" + version + " available (no jar to replace)";
            return;
        }
        state = "Downloading v" + version + "...";
        Path dir = FabricLoader.getInstance().getGameDir().resolve("mods").resolve(".rke-update");
        Files.createDirectories(dir);
        Path part = dir.resolve(name + ".part");
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(2))
                .header("User-Agent", "RiftKingExtras-updater").GET().build();
        HttpResponse<InputStream> res = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
        if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode());
        try (InputStream in = res.body()) {
            Files.copy(in, part, StandardCopyOption.REPLACE_EXISTING);
        }
        if (Files.size(part) < 100_000) throw new IllegalStateException("download too small");
        Path jar = dir.resolve(name);
        Files.move(part, jar, StandardCopyOption.REPLACE_EXISTING);
        synchronized (AutoUpdater.class) {
            pendingJar = jar;
            oldJar = current;
            if (!hookAdded) {
                hookAdded = true;
                Runtime.getRuntime().addShutdownHook(new Thread(AutoUpdater::swap, "RKE update swap"));
            }
        }
        downloaded = version;
        told = false;
        state = "v" + version + " ready - restart the game";
    }

    /** At shutdown: old jar out, new jar in. On Windows the running jar is locked, so a small script does it after exit. */
    private static void swap() {
        Path neu = pendingJar, old = oldJar;
        if (neu == null || old == null || !Files.exists(neu)) return;
        Path target = old.getParent().resolve(neu.getFileName().toString());
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        try {
            if (!windows) {
                Files.deleteIfExists(old);
                Files.move(neu, target, StandardCopyOption.REPLACE_EXISTING);
                return;
            }
            Path bat = neu.getParent().resolve("rke-update.bat");
            String script = "@echo off\r\n"
                    + "for /l %%i in (1,1,60) do (\r\n"
                    + "  del /f /q \"" + old + "\" >nul 2>&1\r\n"
                    + "  if not exist \"" + old + "\" goto swap\r\n"
                    + "  ping 127.0.0.1 -n 2 >nul\r\n"
                    + ")\r\n"
                    + "exit /b\r\n"
                    + ":swap\r\n"
                    + "move /y \"" + neu + "\" \"" + target + "\" >nul\r\n"
                    + "del \"%~f0\"\r\n";
            Files.writeString(bat, script, StandardCharsets.UTF_8);
            new ProcessBuilder("cmd.exe", "/c", "start", "\"RKE update\"", "/min", "cmd.exe", "/c", bat.toString()).start();
        } catch (Exception ignored) {
            // the old version stays
        }
    }

    /** The jar this mod runs from, or null (e.g. when started from a folder in the dev setup). */
    private static Path ownJar() {
        ModContainer c = FabricLoader.getInstance().getModContainer(RiftKingExtrasClient.MOD_ID).orElse(null);
        if (c == null) return null;
        for (Path p : c.getOrigin().getPaths()) {
            if (p.getFileName() != null && p.getFileName().toString().endsWith(".jar") && Files.isRegularFile(p)) return p;
        }
        return null;
    }

    private static String get(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                .header("User-Agent", "RiftKingExtras-updater").header("Accept", "application/vnd.github+json").GET().build();
        HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) throw new IllegalStateException("HTTP " + res.statusCode());
        return res.body();
    }

    /** True if version a is newer than b (numbers compared part by part). */
    static boolean newer(String a, String b) {
        if (a == null || b == null) return false;
        String[] x = a.split("[.+-]"), y = b.split("[.+-]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? num(x[i]) : 0, q = i < y.length ? num(y[i]) : 0;
            if (p != q) return p > q;
        }
        return false;
    }

    private static int num(String s) {
        try {
            return Integer.parseInt(s.replaceAll("\\D", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
