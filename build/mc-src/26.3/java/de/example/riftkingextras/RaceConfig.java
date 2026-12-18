package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Settings of the collection race HUD, stored in config/riftkingextras-race.json. */
public final class RaceConfig {
    public static volatile boolean enabled = false;
    public static volatile String collection = "Timite"; // typed name, matched with the Elite leaderboards
    public static volatile String rival = "top";         // "top" = the number 1, or a player name
    public static volatile String deadline = "";         // yyyy-MM-dd; empty = 60 days from the first start

    /** More races that are only shown in the graph: a collection with one or more rivals. */
    public static final class Track {
        public String collection = "";
        public String rivals = "top";   // comma separated: names, "top", "#2"

        public Track() {}

        public Track(String collection, String rivals) {
            this.collection = collection;
            this.rivals = rivals;
        }
    }

    public static final java.util.List<Track> tracks = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static int x = 8, y = 190;
    // the race graph as a HUD
    public static volatile boolean graphHud = false;
    public static int gx = 8, gy = 260;
    public static volatile float gscale = 1.0f;
    public static volatile int graphRange = 2;      // 0 = 1H, 1 = 24H, 2 = 7D, 3 = 30D
    public static volatile int graphPage = -1;      // -1 = the page open in the graph screen, otherwise a page index
    public static volatile int graphCycle = 0;      // seconds per page when flipping through all pages, 0 = off
    public static volatile float scale = 1.0f;
    public static volatile boolean forecast = true;       // rival forecast lines in the HUD

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-race.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static final DateTimeFormatter SHOWN = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private static class Data {
        boolean enabled = false;
        String collection = "Timite", rival = "top", deadline = "";
        int x = 8, y = 190;
        float scale = 1.0f;
        boolean forecast = true;
        java.util.List<Track> tracks = new java.util.ArrayList<>();
        boolean graphHud = false;
        int gx = 8, gy = 260, graphRange = 2, graphPage = -1, graphCycle = 0;
        int rangeVersion = 0; // 1 since the 1H range came first
        float gscale = 1.0f;
    }

    private RaceConfig() {}

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = GSON.fromJson(Files.readString(FILE), Data.class);
                if (d != null) {
                    enabled = d.enabled;
                    if (d.collection != null && !d.collection.isBlank()) collection = d.collection;
                    if (d.rival != null) rival = d.rival;
                    if (d.deadline != null) deadline = d.deadline;
                    x = d.x; y = d.y; forecast = d.forecast;
                    if (d.scale >= 0.25f && d.scale <= 2.0f) scale = d.scale;
                    graphHud = d.graphHud; gx = d.gx; gy = d.gy; graphRange = Math.max(0, Math.min(3, d.graphRange + (d.rangeVersion < 1 ? 1 : 0)));
                    graphPage = d.graphPage; graphCycle = Math.max(0, d.graphCycle);
                    if (d.gscale >= 0.25f && d.gscale <= 2.0f) gscale = d.gscale;
                    tracks.clear();
                    if (d.tracks != null) for (Track t : d.tracks) if (t != null && t.collection != null && !t.collection.isBlank()) tracks.add(t);
                }
            }
        } catch (Exception ignored) {}
        if (deadline.isBlank()) {
            deadline = LocalDate.now().plusDays(60).toString();
            save();
        }
    }

    public static synchronized void save() {
        try {
            Data d = new Data();
            d.enabled = enabled; d.collection = collection; d.rival = rival; d.deadline = deadline;
            d.x = x; d.y = y; d.scale = scale; d.forecast = forecast;
            d.tracks = new java.util.ArrayList<>(tracks);
            d.graphHud = graphHud; d.gx = gx; d.gy = gy; d.gscale = gscale;
            d.graphRange = graphRange; d.graphPage = graphPage; d.graphCycle = graphCycle; d.rangeVersion = 1;
            Files.writeString(FILE, GSON.toJson(d));
        } catch (Exception ignored) {}
    }

    /** The deadline as a date (60 days from today if it cannot be read). */
    static LocalDate deadlineDate() {
        try {
            return LocalDate.parse(deadline);
        } catch (DateTimeParseException e) {
            return LocalDate.now().plusDays(60);
        }
    }

    /** Reads a date typed as dd.MM.yyyy or yyyy-MM-dd; null if it is neither. */
    static LocalDate parseTyped(String text) {
        String t = text.trim();
        try {
            return LocalDate.parse(t, SHOWN);
        } catch (DateTimeParseException ignored) {
            // try the other format
        }
        try {
            return LocalDate.parse(t);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
