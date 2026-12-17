package de.example.riftkingextras;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2fStack;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Drop reveals: when a rare drop message comes in, the message is held back and a short animation plays over the game
 * first: a crate falls in, shakes, cracks and bursts, and only then you see what dropped, with its price and how many
 * you have had. You keep playing while it runs. The build-up is the same for every drop (nothing in it hints at the
 * result), chat that arrives meanwhile is held and put back in order afterwards, and a held key skips to the result.
 */
public final class Drops {
    private Drops() {}

    // ------------------------------------------------------------------ stats

    public static final class ItemStat {
        public String name = "";
        public int color = 0xFFFFFFFF;
        public int count = 0;
        public long first = 0, last = 0;
        public double bestPrice = 0;
    }

    public static final class Data {
        public Map<String, ItemStat> items = new HashMap<>();
        public int total = 0;
        public double totalValue = 0;
        public long lastDrop = 0;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("riftkingextras-drops.json");
    private static Data data;

    public static Data data() {
        if (data == null) {
            try {
                if (Files.exists(FILE)) data = GSON.fromJson(Files.readString(FILE, StandardCharsets.UTF_8), Data.class);
            } catch (Exception e) {
                System.err.println("[MelonClient] drops: " + e);
            }
            if (data == null) data = new Data();
            if (data.items == null) data.items = new HashMap<>();
        }
        return data;
    }

    private static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(data()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[MelonClient] drops: " + e);
        }
    }

    // ------------------------------------------------------------------ detection

    public enum Tier {
        RARE("RARE DROP!", 0xFFFFAA00, 1), PET("PET DROP!", 0xFFFFAA00, 2), VERY_RARE("VERY RARE DROP!", 0xFF5555FF, 2),
        CRAZY_RARE("CRAZY RARE DROP!", 0xFFFF55FF, 3), INSANE("INSANE DROP!", 0xFFFF5555, 4);
        final String prefix;
        final int color, level;

        Tier(String prefix, int color, int level) {
            this.prefix = prefix;
            this.color = color;
            this.level = level;
        }
    }

    private static final Pattern MF = Pattern.compile("\\s*\\(\\+[^)]*\\)\\s*$");
    private static final Pattern FOUND = Pattern.compile("^(?:\\[[^\\]]*\\]\\s*)?(\\w+) just found an? (.+?)!?$");
    private static final Pattern COUNT = Pattern.compile("^(\\d+)x\\s+");

    /** One drop: what, how many, the colour of its name, its rarity tier and the extra note (magic find). */
    record Drop(Tier tier, String name, int count, int color, String note, boolean test, DropScenes.Scene scene, int noteColor) {
        Drop(Tier tier, String name, int count, int color, String note, boolean test, DropScenes.Scene scene) {
            this(tier, name, count, color, note, test, scene, noteColorOf(note));
        }

        /** The SkyBlock id used for prices (pets with their rarity). */
        String priceId() {
            return tier == Tier.PET ? DropPrices.petId(name, color) : DropPrices.id(name);
        }

        double price() {
            double p = DropPrices.priceById(priceId());
            return p > 0 ? p * count : -1;
        }
    }

    static Drop parse(Component message) {
        String text = message.getString().replaceAll("§.", "").trim();
        // some drops come framed by lines of dashes: use the line with the drop
        if (text.contains("\n")) {
            for (String line : text.split("\n")) {
                String l = line.trim();
                if (l.contains("DROP!")) {
                    text = l;
                    break;
                }
            }
        }
        Tier tier = null;
        // the longest prefix first ("VERY RARE DROP!" also contains "RARE DROP!")
        for (Tier t : new Tier[]{Tier.CRAZY_RARE, Tier.VERY_RARE, Tier.INSANE, Tier.PET, Tier.RARE}) {
            if (text.startsWith(t.prefix)) {
                tier = t;
                break;
            }
        }
        if (tier == null) return null;
        String rest = text.substring(tier.prefix.length()).trim();
        String note = "";
        Matcher mf = MF.matcher(rest);
        if (mf.find()) {
            note = mf.group().trim();
            rest = rest.substring(0, mf.start()).trim();
        }
        int count = 1;
        Matcher c = COUNT.matcher(rest);
        if (c.find()) {
            count = Integer.parseInt(c.group(1));
            rest = rest.substring(c.end());
        }
        // "CRAZY RARE DROP! <player> just found a Ray of Helios!" (Garden): only your own
        Matcher found = FOUND.matcher(rest);
        if (found.matches()) {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            String me = player == null ? "" : player.getName().getString();
            if (!found.group(1).equalsIgnoreCase(me)) return null;
            rest = found.group(2).trim();
        }
        if (rest.isEmpty()) return null;
        return new Drop(tier, rest, count, nameColor(message, rest), note, false, DropScenes.pick(rest), note.isEmpty() ? 0xFF55FFFF : styleColor(message, note.length() > 4 ? note.substring(2, Math.min(note.length() - 1, 6)) : note, noteColorOf(note)));
    }

    /** The colour of the bonus note: Magic Find aqua, Overbloom (Garden) pink, others light gray, unless Hypixel coloured it. */
    static int noteColorOf(String note) {
        if (note.contains("Overbloom")) return 0xFFFF55FF;
        if (note.contains("Magic Find")) return 0xFF55FFFF;
        return 0xFFC8CDD2;
    }

    /** The colour of the part of the message that contains probe, or fallback. */
    private static int styleColor(Component message, String probe, int fallback) {
        int[] found = {fallback};
        message.visit((style, part) -> {
            if (part.contains(probe) && style.getColor() != null) {
                found[0] = 0xFF000000 | style.getColor().getValue();
                return Optional.of(Boolean.TRUE);
            }
            return Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
        return found[0];
    }

    /** The colour Hypixel gave the item name (its rarity colour). */
    private static int nameColor(Component message, String name) {
        int[] found = {0xFFFFFFFF};
        String probe = name.length() > 3 ? name.substring(0, 3) : name;
        message.visit((style, part) -> {
            if (part.contains(probe) || name.contains(part.trim()) && !part.isBlank() && part.trim().length() > 2) {
                TextColor col = style.getColor();
                if (col != null) {
                    found[0] = 0xFF000000 | col.getValue();
                    return Optional.of(Boolean.TRUE);
                }
            }
            return Optional.empty();
        }, net.minecraft.network.chat.Style.EMPTY);
        return found[0];
    }

    // ------------------------------------------------------------------ chat hold

    private static final List<Component> HELD = new ArrayList<>();
    private static Consumer<Component> handlers = m -> {};

    /** The normal chat handlers of the mod, so held messages are still counted by the trackers right away. */
    static void setHandlers(Consumer<Component> h) {
        handlers = h;
    }

    /** ALLOW_GAME: false holds the message back (a drop that gets a reveal, or any chat while one plays). */
    static boolean allowChat(Component message, boolean overlay) {
        if (overlay || !MiscConfig.drops) return true;
        Drop d = parse(message);
        if (d != null && SkyBlockState.onSkyBlock) {
            double p = d.price();
            if (MiscConfig.dropsMinPrice > 0 && p >= 0 && p < MiscConfig.dropsMinPrice) {
                count(d, p); // too cheap for a show: counted, shown normally
                return true;
            }
            HELD.add(message);
            handlers.accept(message);
            start(d, p);
            return false;
        }
        if (playing() && MiscConfig.dropsHoldChat) {
            HELD.add(message);
            handlers.accept(message);
            return false;
        }
        return true;
    }

    private static void release() {
        if (HELD.isEmpty()) return;
        List<Component> out = new ArrayList<>(HELD);
        HELD.clear();
        for (Component c : out) ChatOut.send(c);
    }

    private static void count(Drop d, double price) {
        if (d.test()) return;
        Data s = data();
        ItemStat it = s.items.computeIfAbsent(d.name().toLowerCase(Locale.ROOT), k -> new ItemStat());
        it.name = d.name();
        it.color = d.color();
        it.count += d.count();
        long now = System.currentTimeMillis();
        if (it.first == 0) it.first = now;
        it.last = now;
        if (price > it.bestPrice) it.bestPrice = price;
        s.total += d.count();
        SessionStats.drops += d.count();
        if (price > 0) s.totalValue += price;
        s.lastDrop = now;
        save();
    }

    // ------------------------------------------------------------------ the show

    private static Drop current;
    private static double currentPrice = -1;
    private static long start = 0, lastFrame = 0;
    private static int countBefore = 0;
    private static long lastBefore = 0;
    private static int beatsPlayed = 0;
    private static boolean burstDone = false, skipped = false;
    private static final Random RNG = new Random();
    private static long seed = 0;
    private static KeyMapping skipKey;
    private static long skipHeldSince = 0;

    static void init(KeyMapping.Category category) {
        skipKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.riftkingextras.drop_skip", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.KEY_BACKSPACE, category));
    }

    public static boolean playing() {
        return current != null;
    }

    private static long buildMs() {
        return MiscConfig.dropsShort ? 1300 : 2600;
    }

    private static long showMs() {
        return current != null && current.tier().level >= 3 ? 5500 : 4200;
    }

    static void start(Drop d, double price) {
        if (current != null) finish(); // one at a time: the earlier one jumps to its end
        ItemStat before = data().items.get(d.name().toLowerCase(Locale.ROOT));
        countBefore = before == null ? 0 : before.count;
        lastBefore = before == null ? 0 : before.last;
        current = d;
        currentPrice = price;
        start = System.currentTimeMillis();
        beatsPlayed = 0;
        burstDone = false;
        skipped = false;
        seed = RNG.nextLong();
        count(d, price);
    }

    /** /mc drops scene <name>: a made-up drop with that scene, not counted. */
    static void test(DropScenes.Scene scene) {
        String[][] samples = switch (scene) {
            case GRAVE -> new String[][]{{"Scythe Blade", "FFFFAA00"}, {"Smite VII", "FF5555FF"}};
            case COCOON -> new String[][]{{"Digested Mosquito", "FFFFAA00"}, {"Tarantula Talisman", "FF5555FF"}};
            case HELLION -> new String[][]{{"High Class Archfiend Dice", "FFFFAA00"}, {"Kelvin Inverter", "FFFF55FF"}};
            case HOWL -> new String[][]{{"Overflux Capacitor", "FFFFAA00"}, {"Red Claw Egg", "FFAA00AA"}};
            case VOID -> new String[][]{{"Judgement Core", "FFFFAA00"}, {"Pocket Espresso Machine", "FF5555FF"}};
            case END -> new String[][]{{"Summoning Eye", "FFAA00AA"}};
            case RIFT -> new String[][]{{"Celadon Dye", "FFFFAA00"}};
            case VAMPIRE -> new String[][]{{"Unfanged Vampire Part", "FFAA00AA"}, {"McGrubber's Burger", "FFFFAA00"}};
            case GEODE -> new String[][]{{"Scatha", "FFFFAA00"}, {"Flawless Jade Gemstone", "FFAA00AA"}};
            case CATCH -> new String[][]{{"Megalodon", "FFFFAA00"}, {"Deep Sea Orb", "FFAA00AA"}};
            case LAVA -> new String[][]{{"Radioactive Vial", "FFFF55FF"}, {"Magma Lord Gauntlet", "FFFFAA00"}};
            case TREASURE -> new String[][]{{"Minos Relic", "FFFFAA00"}, {"Chimera I", "FFAA00AA"}};
            case HARVEST -> new String[][]{{"Ray of Helios", "FFFFAA00"}};
            default -> new String[][]{{"Enchanted Book", "FF5555FF"}, {"Warden Heart", "FFFFAA00"}};
        };
        String[] s = samples[RNG.nextInt(samples.length)];
        Tier tier = s[0].equals("Scatha") || s[0].equals("Megalodon") ? Tier.PET
                : s[1].equals("FFFFAA00") ? Tier.CRAZY_RARE : s[1].equals("FFAA00AA") ? Tier.VERY_RARE : Tier.RARE;
        String note = scene == DropScenes.Scene.HARVEST ? "(+340 \u273F Overbloom)" : "(+250% \u272F Magic Find)";
        Drop d = new Drop(tier, s[0], 1, (int) Long.parseLong(s[1], 16), note, true, scene);
        start(d, d.price());
    }

    /** /mc drops test: plays a made-up drop, not counted. */
    static void test(int tierLevel) {
        String[][] samples = {
                {"Enchanted Book", "FF5555FF"}, {"Severed Pincer", "FF5555FF"}, {"Warden Heart", "FFFFAA00"},
                {"Scythe Blade", "FFFFAA00"}, {"Overflux Capacitor", "FFFF55FF"}};
        int i = Math.max(0, Math.min(samples.length - 1, tierLevel));
        Tier tier = switch (i) {
            case 0 -> Tier.RARE;
            case 1 -> Tier.VERY_RARE;
            case 2, 3 -> Tier.CRAZY_RARE;
            default -> Tier.INSANE;
        };
        start(new Drop(tier, samples[i][0], 1, (int) Long.parseLong(samples[i][1], 16), "(+250% ✯ Magic Find)", true, DropScenes.Scene.CRATE), -1);
    }

    static void stop() {
        if (current != null) finish();
    }

    private static void finish() {
        current = null;
        release();
    }

    static void tick(Minecraft mc) {
        DropPrices.refresh();
        if (current == null) {
            if (!HELD.isEmpty()) release();
            return;
        }
        long age = System.currentTimeMillis() - start;
        // hold the skip key: straight to the result (and away when you hold it again during the result)
        if (skipKey != null && skipKey.isDown() && mc.gui.screen() == null) {
            if (skipHeldSince == 0) skipHeldSince = System.currentTimeMillis();
            if (System.currentTimeMillis() - skipHeldSince > 350) {
                skipHeldSince = 0;
                if (age < buildMs()) {
                    start -= buildMs() - age;
                    skipped = true;
                } else {
                    finish();
                    return;
                }
            }
        } else skipHeldSince = 0;
        if (age > buildMs() + showMs()) finish();
    }

    /** Some versions hand out sound events as holders. */
    static void sound(net.minecraft.core.Holder<SoundEvent> ev, float pitch, float vol) {
        sound(ev.value(), pitch, vol);
    }

    static void sound(SoundEvent ev, float pitch, float vol) {
        try {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev, pitch, vol * MiscConfig.dropsVolume / 100f));
        } catch (Throwable ignored) {
        }
    }

    // colours that flicker during the build-up; the last one shown is the true one
    private static final int[] FLICKER = {0xFFFFFFFF, 0xFF55FF55, 0xFF5555FF, 0xFFAA00AA, 0xFFFFAA00, 0xFFFF55FF, 0xFF55FFFF};

    static void render(GuiGraphicsExtractor g) {
        if (current == null) return;
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        Drop d = current;
        long now = System.currentTimeMillis();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        long age = now - start;
        long build = buildMs(), show = showMs();
        int sw = g.guiWidth(), sh = g.guiHeight();
        int cx = sw / 2, cy = sh / 2 - 10;
        boolean calm = MiscConfig.dropsCalm;
        int accent = Theme.accent();

        // backdrop: fades in, out at the end
        float fadeIn = Math.min(1f, age / 300f), fadeOut = Math.min(1f, Math.max(0f, (build + show - age) / 400f));
        float back = Math.min(fadeIn, fadeOut);
        g.fill(0, 0, sw, sh, (int) (back * 0x90) << 24);
        // vignette
        for (int i = 0; i < 6; i++) {
            int a = (int) (back * (0x28 - i * 4));
            if (a <= 0) continue;
            int m = i * 10;
            g.fill(0, m, sw, m + 10, a << 24);
            g.fill(0, sh - m - 10, sw, sh - m, a << 24);
        }

        if (age < build) {
            buildUp(g, font, d, age, build, cx, cy, calm, accent);
        } else {
            if (!burstDone) {
                burstDone = true;
                burst(d);
            }
            showcase(g, font, d, age - build, show, cx, cy, calm, back);
        }
    }

    /** The build-up of the drop's scene: it comes in, shakes harder and harder and starts to glow through. */
    private static void buildUp(GuiGraphicsExtractor g, Font font, Drop d, long age, long build, int cx, int cy, boolean calm, int accent) {
        float t = age / (float) build; // 0..1
        DropScenes.Scene scene = d.scene();
        // the crate falls in with a bounce, the other scenes zoom in
        float in = Math.min(1f, t / 0.18f);
        float ease = 1 - (1 - in) * (1 - in);
        float y = cy, zoom = 1f;
        if (scene == DropScenes.Scene.CRATE) {
            y = cy - 120 * (1 - ease);
            if (in >= 1f && t < 0.26f) y -= (float) Math.sin((t - 0.18f) / 0.08f * Math.PI) * 5;
        } else zoom = 0.6f + 0.4f * ease;
        float shakeAmp = calm ? 0 : Math.max(0, (t - 0.25f)) * (scene == DropScenes.Scene.CRATE ? 6f : 3.5f);
        Random r = new Random(seed + age / 40);
        float sx = (r.nextFloat() - 0.5f) * 2 * shakeAmp, sy = (r.nextFloat() - 0.5f) * 2 * shakeAmp;

        // beats that speed up: the same rhythm for every drop
        int beat = (int) (Math.pow(t, 0.6) * 14);
        if (beat > beatsPlayed && t > 0.2f) {
            beatsPlayed = beat;
            DropScenes.beat(scene, beat);
        }
        // flicker colour: random over the palette, the true colour only in the last 12 %
        int glow = t > 0.88f ? d.color() : FLICKER[new Random(seed + age / 160).nextInt(FLICKER.length)];
        float crack = Math.min(1f, Math.max(0, (t - 0.35f) / 0.6f));

        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(cx + sx, y + sy);
        float big = MiscConfig.dropsSize / 100f;
        pose.scale(zoom * big, zoom * big);
        if (t > 0.3f && scene == DropScenes.Scene.CRATE) {
            float rays = Math.min(1f, (t - 0.3f) / 0.5f);
            pose.pushMatrix();
            pose.rotate((float) (age / 1400.0 * Math.PI));
            for (int i = 0; i < 8; i++) {
                pose.rotate((float) (Math.PI / 4));
                g.fill(-2, -70, 2, -16, ((int) (rays * 0x50) << 24) | (glow & 0xFFFFFF));
            }
            pose.popMatrix();
        }
        DropScenes.draw(g, scene, t, age, glow, crack, seed, accent);
        pose.popMatrix();
        // where it comes from
        if (scene != DropScenes.Scene.CRATE) {
            String title = scene.title.toUpperCase(Locale.ROOT);
            int a = (int) (Math.min(1f, t / 0.2f) * 200);
            g.text(font, title, cx - font.width(title) / 2, cy - Math.round(78 * big), (a << 24) | (scene.second & 0xFFFFFF), true);
        }
        String hint = MiscConfig.dropsShowHint ? "hold " + keyName() + " to skip" : "";
        if (!hint.isEmpty()) g.text(font, hint, cx - font.width(hint) / 2, cy + Math.round(62 * big), 0x80FFFFFF, false);
    }

    private static final List<float[]> SHARDS = new ArrayList<>();

    private static void burst(Drop d) {
        SHARDS.clear();
        Random r = new Random(seed);
        int n = MiscConfig.dropsCalm ? 10 : 34;
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            float speed = 60 + r.nextFloat() * 140;
            // x, y, vx, vy, size, kind(0 wood, 1 glow)
            SHARDS.add(new float[]{0, 0, (float) Math.cos(a) * speed, (float) Math.sin(a) * speed - 60, 2 + r.nextInt(3), r.nextFloat() < 0.45f ? 1 : 0});
        }
        DropScenes.burst(d.scene());
        if (d.tier().level >= 3) {
            sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.9f);
            if (MiscConfig.levelConfetti && !MiscConfig.dropsCalm) Extras.confetti();
            if (!d.test()) {
                Companion.cheer(d.name() + "!!");
                FunEffects.flash(0xFFD84A);
                Achievements.count(a -> a.crazyDrops++);
            }
        }
        else if (d.tier().level == 2) sound(SoundEvents.PLAYER_LEVELUP, 1.2f, 0.8f);
        else sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f, 0.9f);
    }

    /** The result: flash, flying shards, the item name big in its colour, the price counting up and your count. */
    private static void showcase(GuiGraphicsExtractor g, Font font, Drop d, long age, long show, int cx, int cy, boolean calm, float alpha) {
        float t = age / 1000f;
        int color = d.color();
        // flash
        if (!calm && age < 250) {
            int a = (int) ((1 - age / 250f) * 0xA0);
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), (a << 24) | (color & 0xFFFFFF));
        }
        // rotating rays behind the result, bigger for rarer drops
        Matrix3x2fStack pose = g.pose();
        int rayLen = 40 + d.tier().level * 22;
        float rayIn = Math.min(1f, age / 400f);
        pose.pushMatrix();
        pose.translate(cx, cy);
        pose.rotate((float) (age / 3000.0 * Math.PI));
        int rays = 6 + d.tier().level * 2;
        for (int i = 0; i < rays; i++) {
            pose.rotate((float) (Math.PI * 2 / rays));
            int a = (int) (rayIn * alpha * 0x38);
            g.fill(-3, -rayLen, 3, -10, (a << 24) | (color & 0xFFFFFF));
        }
        pose.popMatrix();
        // shards
        float dt = Math.min(0.05f, 0.016f);
        for (float[] s : SHARDS) {
            float st = age / 1000f;
            float x = s[2] * st, y = s[3] * st + 160 * st * st;
            int a = (int) (Math.max(0, 1 - st / 1.4f) * 255 * alpha);
            if (a <= 0) continue;
            int c = s[5] == 1 ? (color & 0xFFFFFF) : DropScenes.debris(d.scene());
            g.fill(Math.round(cx + x), Math.round(cy + y), Math.round(cx + x + s[4]), Math.round(cy + y + s[4]), (a << 24) | c);
        }
        int a8 = (int) (alpha * 255) << 24;
        // label: "CRAZY RARE DROP!"
        String label = d.tier().prefix;
        float pop = Math.min(1f, age / 220f);
        float scale = 1f + (1 - pop) * 0.6f;
        pose.pushMatrix();
        pose.translate(cx, cy - 34);
        pose.scale(scale * 1.1f, scale * 1.1f);
        g.text(font, label, -font.width(label) / 2, -4, a8 | (d.tier().color & 0xFFFFFF), true);
        pose.popMatrix();
        // the item name, big, in its own colour
        String name = (d.count() > 1 ? d.count() + "x " : "") + d.name();
        float nameScale = Math.min(2.2f, (g.guiWidth() - 40) / (float) Math.max(1, font.width(name)));
        float nIn = Math.min(1f, Math.max(0f, (age - 120) / 260f));
        pose.pushMatrix();
        pose.translate(cx, cy - 6);
        pose.scale(nameScale * (0.6f + 0.4f * nIn), nameScale * (0.6f + 0.4f * nIn));
        g.text(font, name, -font.width(name) / 2, -4, ((int) (alpha * nIn * 255) << 24) | (color & 0xFFFFFF), true);
        pose.popMatrix();
        int lineY = cy + 18;
        if (!d.note().isEmpty()) {
            g.text(font, d.note(), cx - font.width(d.note()) / 2, lineY, a8 | (d.noteColor() & 0xFFFFFF), true);
            lineY += 12;
        }
        // price, counting up over 1.2 s (an Auction House price can still arrive while it shows)
        if (currentPrice <= 0) currentPrice = d.price();
        if (currentPrice > 0) {
            float up = Math.min(1f, Math.max(0f, (age - 400) / 1200f));
            up = 1 - (1 - up) * (1 - up) * (1 - up);
            String price = TrackerHud.fmt(Math.round(currentPrice * up)) + " coins";
            g.text(font, price, cx - font.width(price) / 2, lineY, a8 | 0xFFAA00, true);
            lineY += 12;
        }
        // your count
        if (age > 900) {
            String info;
            if (d.test()) info = "Test - not counted";
            else if (countBefore == 0) info = "Your first one!";
            else {
                String since = lastBefore > 0 ? " - last one " + ago(System.currentTimeMillis() - lastBefore) + " ago" : "";
                info = "#" + (countBefore + d.count()) + since;
            }
            g.text(font, info, cx - font.width(info) / 2, lineY, a8 | 0xC8CDD2, true);
        }
    }

    static String ago(long ms) {
        long m = ms / 60_000;
        if (m < 1) return "less than a minute";
        if (m < 60) return m + " min";
        long h = m / 60;
        if (h < 48) return h + " h";
        return (h / 24) + " days";
    }

    private static String keyName() {
        try {
            return skipKey.getTranslatedKeyMessage().getString();
        } catch (Throwable e) {
            return "Backspace";
        }
    }
}
