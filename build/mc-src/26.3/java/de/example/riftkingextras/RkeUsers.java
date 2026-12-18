package de.example.riftkingextras;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * The players that use MelonClient: the list users.txt in the GitHub repo (one name per line), loaded in the
 * background at the start and every 10 minutes. You yourself always count as a user.
 */
public final class RkeUsers {
    private static final String URL = "https://raw.githubusercontent.com/MelonKingDe/RiftKingExtras/main/users.txt";
    private static final long REFRESH_MS = 10 * 60 * 1000L;
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();

    private static volatile Set<String> names = Set.of();
    private static volatile java.util.Map<String, String> outfits = java.util.Map.of();

    /** The shared outfit of a player ("Name | cape,wings,aura,hat,orbit,..." in users.txt), or null. */
    public static String outfit(String name) {
        refreshIfDue();
        return name == null ? null : outfits.get(name.toLowerCase(Locale.ROOT));
    }
    private static volatile long lastLoad = 0;
    private static volatile boolean loading = false;

    private RkeUsers() {}

    public static boolean isUser(String name) {
        refreshIfDue();
        return name != null && names.contains(name.toLowerCase(Locale.ROOT));
    }

    private static void refreshIfDue() {
        long now = System.currentTimeMillis();
        if (loading || now - lastLoad < REFRESH_MS) return;
        loading = true;
        lastLoad = now;
        Thread t = new Thread(() -> {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(URL + "?t=" + (now / REFRESH_MS)))
                        .timeout(Duration.ofSeconds(15)).GET().build();
                HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
                if (res.statusCode() == 200) {
                    Set<String> out = new HashSet<>();
                    java.util.Map<String, String> fits = new java.util.HashMap<>();
                    for (String line : res.body().split("\\R")) {
                        String s = line.trim();
                        if (s.isEmpty() || s.startsWith("#")) continue;
                        int bar = s.indexOf('|');
                        String name = (bar >= 0 ? s.substring(0, bar) : s).trim().toLowerCase(Locale.ROOT);
                        out.add(name);
                        if (bar >= 0) fits.put(name, s.substring(bar + 1).trim());
                    }
                    names = out;
                    outfits = fits;
                } else {
                    lastLoad = now - REFRESH_MS + 60_000; // try again in a minute
                }
            } catch (Exception e) {
                lastLoad = now - REFRESH_MS + 60_000;
            } finally {
                loading = false;
            }
        }, "RKE users");
        t.setDaemon(true);
        t.start();
    }
}
