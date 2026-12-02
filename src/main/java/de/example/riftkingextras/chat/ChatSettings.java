package de.example.riftkingextras.chat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/** All chat settings, saved in config/riftkingextras-chat.json. */
public final class ChatSettings {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-chat.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** A rule that decides whether a chat message matches (for tabs and highlights). */
    public static final class Rule {
        public String type = "WORD";   // EVERYTHING, MY_NAME, PLAYER, WORD, STARTS_WITH, REGEX
        public String value = "";
        public boolean enabled = true;

        public Rule() {}

        public Rule(String type, String value) {
            this.type = type;
            this.value = value;
        }
    }

    public static final class Tab {
        public String name = "Tab";
        public List<Rule> rules = new ArrayList<>();
        public boolean ownWindow = false;     // also shown in its own window
        public boolean hideFromMain = false;  // and no longer in the main chat
        public int windowX = 4, windowY = 40, windowWidth = 220, windowLines = 8;
        public transient int unread = 0;

        public Tab() {}

        public Tab(String name, Rule... rules) {
            this.name = name;
            this.rules.addAll(List.of(rules));
        }
    }

    public static final class Highlight {
        public Rule rule = new Rule();
        public int color = 0xFFD54F;  // -1 = no color
        public boolean sound = false;
        public boolean hide = false;
        public boolean enabled = true;

        public Highlight() {}

        public Highlight(Rule rule, int color, boolean sound, boolean hide) {
            this.rule = rule;
            this.color = color;
            this.sound = sound;
            this.hide = hide;
        }
    }

    public static final class Data {
        // appearance
        public boolean splitChat = true, chatHeads = true, smoothChat = true;
        // messages
        public boolean highlights = true, stackDuplicates = true, longerHistory = true, keepWhenLeaving = true;
        public int historySize = 1000;
        // tools
        public boolean search = true, clickToCopy = true, textSelection = true, messageMenu = true, peekChat = true;
        public int copyModifier = 0;  // 0 = Ctrl, 1 = Alt
        // window look
        public int background = 50;          // percent
        public int roundedCorners = 0;       // px
        public boolean showWindow = true, showTabs = false, lockWindow = false, alignRight = false, fontShadow = true;
        public boolean rkeStyle = true, newestOnTop = false;
        public int offsetX = 0, offsetY = 0;
        // tabs and highlights
        public List<Tab> tabs = new ArrayList<>();
        public List<Highlight> highlightRules = new ArrayList<>();
        public int activeTab = -1;  // -1 = all messages
    }

    public static Data d = defaults();

    private ChatSettings() {}

    private static Data defaults() {
        Data d = new Data();
        d.tabs.add(new Tab("Party", new Rule("STARTS_WITH", "Party >")));
        d.tabs.add(new Tab("Guild", new Rule("STARTS_WITH", "Guild >"), new Rule("STARTS_WITH", "Officer >")));
        d.tabs.add(new Tab("Co-op", new Rule("STARTS_WITH", "Co-op >")));
        d.tabs.add(new Tab("Private", new Rule("STARTS_WITH", "From "), new Rule("STARTS_WITH", "To ")));
        d.highlightRules.add(new Highlight(new Rule("MY_NAME", ""), 0xFFD54F, true, false));
        return d;
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data loaded = GSON.fromJson(Files.readString(FILE), Data.class);
                if (loaded != null) {
                    if (loaded.tabs == null) loaded.tabs = new ArrayList<>();
                    if (loaded.highlightRules == null) loaded.highlightRules = new ArrayList<>();
                    loaded.historySize = Math.max(100, Math.min(10000, loaded.historySize));
                    if (loaded.activeTab >= loaded.tabs.size()) loaded.activeTab = -1;
                    d = loaded;
                }
            } else {
                save();
            }
        } catch (Exception ignored) {
        }
    }

    public static synchronized void save() {
        try {
            Files.writeString(FILE, GSON.toJson(d));
        } catch (Exception ignored) {
        }
    }
}
