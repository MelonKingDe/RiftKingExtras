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

    /** How one chat window looks. */
    public static final class Look {
        public int background = 50;          // percent
        public int roundedCorners = 0;       // px
        public boolean showWindow = true, lockWindow = false, alignRight = false, fontShadow = true;
        public boolean rkeStyle = true, newestOnTop = false;
    }

    public static final class Tab {
        public String name = "Tab";
        public List<Rule> rules = new ArrayList<>();
        public boolean ownWindow = false;     // also shown in its own window
        public boolean hideFromMain = false;  // and no longer in the main chat
        public int windowX = 4, windowY = 40, windowWidth = 220, windowLines = 8;
        public Look look = new Look();
        public String sendCommand = "";     // e.g. "/pc": messages typed while this tab is open go there
        public boolean showTitle = true;    // name bar above its own window
        public transient int unread = 0;
        public transient boolean mentioned = false;  // your name was written in it since you last looked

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
        // window look of the main chat window (each tab window has its own)
        public Look main = new Look();
        public boolean showTabs = false;
        public int offsetX = 0, offsetY = 0;
        public boolean bottomWhenClosed = false; // chat closed: the newest message sits at the very bottom
        public int bottomGap = 3; // pixels between the newest message and the screen edge
        public int mainWidth = 0;  // width of the main chat in px (0 = the vanilla chat width option)
        public boolean visitorsTabAdded = false, discordRuleAdded = false, modTabsAdded = false, sendCommandsAdded = false, deathHideAdded = false;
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
        d.tabs.add(new Tab("Guild", new Rule("STARTS_WITH", "Guild >"), new Rule("STARTS_WITH", "Officer >"), new Rule("STARTS_WITH", "DISCORD")));
        d.tabs.add(new Tab("Co-op", new Rule("STARTS_WITH", "Co-op >")));
        d.tabs.add(new Tab("Private", new Rule("STARTS_WITH", "From "), new Rule("STARTS_WITH", "To ")));
        d.tabs.add(visitorsTab());
        d.visitorsTabAdded = true;
        d.discordRuleAdded = true;
        d.tabs.add(fcTab());
        d.tabs.add(modsTab());
        d.modTabsAdded = true;
        assignSendCommands(d);
        d.sendCommandsAdded = true;
        d.highlightRules.add(new Highlight(new Rule("MY_NAME", ""), 0xFFD54F, true, false));
        d.highlightRules.add(deathRule());
        d.deathHideAdded = true;
        return d;
    }

    /** Visitors on your island or garden: "[SkyBlock] Name is visiting Your Island!" / "... Your Garden!". */
    private static Tab visitorsTab() {
        return new Tab("Visitors", new Rule("REGEX", "^\\[SkyBlock\\] .+ is visiting Your (Island|Garden)!"));
    }

    /** FishMod's chat channel: "[FC] Name: ...". */
    private static Tab fcTab() {
        return new Tab("FC", new Rule("STARTS_WITH", "[FC]"));
    }

    /** Messages of mods. */
    private static Tab modsTab() {
        return new Tab("Mods", new Rule("STARTS_WITH", "[Melon]"), new Rule("STARTS_WITH", "[RKE]"), new Rule("STARTS_WITH", "[DyeAddons]"),
                new Rule("STARTS_WITH", "[FishMod]"), new Rule("STARTS_WITH", "[SkyHanni]"));
    }

    /** Typing in a tab sends to its chat: party /pc, guild /gc, private /r, FC /fc, co-op /cc (found by the rules). */
    private static void assignSendCommands(Data d) {
        for (Tab t : d.tabs) {
            if (t.sendCommand != null && !t.sendCommand.isEmpty()) continue;
            String cmd = "";
            for (String[] p : new String[][]{{"party", "/pc"}, {"guild", "/gc"}, {"from", "/r"}, {"[fc]", "/fc"}, {"co-op", "/cc"}}) {
                if (t.rules.stream().anyMatch(r -> "STARTS_WITH".equals(r.type) && r.value != null && r.value.toLowerCase(java.util.Locale.ROOT).startsWith(p[0]))) {
                    cmd = p[1];
                    break;
                }
            }
            t.sendCommand = cmd;
        }
    }

    /** Hides death messages like "\u2620 Name fell into the void." (they start with the skull). */
    private static Highlight deathRule() {
        return new Highlight(new Rule("STARTS_WITH", "\u2620"), -1, false, true);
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
                    if (loaded.main == null) loaded.main = new Look();
                    for (Tab t : loaded.tabs) if (t.look == null) t.look = new Look();
                    for (Tab t : loaded.tabs) if (t.sendCommand == null) t.sendCommand = "";
                    if (!loaded.deathHideAdded) {
                        loaded.highlightRules.add(deathRule());
                        loaded.deathHideAdded = true;
                    }
                    if (!loaded.sendCommandsAdded) {
                        assignSendCommands(loaded);
                        loaded.sendCommandsAdded = true;
                    }
                    if (!loaded.modTabsAdded) {
                        loaded.tabs.add(fcTab());
                        loaded.tabs.add(modsTab());
                        loaded.modTabsAdded = true;
                    }
                    // MelonClient: its messages start with [Melon] now
                    for (Tab t : loaded.tabs) {
                        if (t.name.equalsIgnoreCase("Mods") && t.rules.stream().anyMatch(r -> "[RKE]".equals(r.value))
                                && t.rules.stream().noneMatch(r -> "[Melon]".equals(r.value))) {
                            t.rules.add(new Rule("STARTS_WITH", "[Melon]"));
                        }
                    }
                    if (!loaded.discordRuleAdded) {
                        // Discord bridge messages ("DISCORD > Name: ...") belong to the guild tab
                        for (Tab t : loaded.tabs) {
                            if (t.name.equalsIgnoreCase("Guild") && t.rules.stream().noneMatch(r -> "DISCORD".equalsIgnoreCase(r.value))) {
                                t.rules.add(new Rule("STARTS_WITH", "DISCORD"));
                            }
                        }
                        loaded.discordRuleAdded = true;
                    }
                    if (!loaded.visitorsTabAdded) {
                        loaded.tabs.add(visitorsTab());
                        loaded.visitorsTabAdded = true;
                    }
                    d = loaded;
                    save();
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
