package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2fStack;

import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * One build-up per drop source: a grave for the Revenant, a cocoon for the Tarantula, fire and dice for the Demonlord,
 * a moon for Sven, a void eye for the Enderman and the End, a tear in reality for the Rift, a geode for mining, a
 * bobber for fishing, buried treasure for Diana, a growing crop for the Garden and the crate for everything else.
 * Every build-up runs the same way for every drop of its source: nothing in it depends on what dropped.
 */
public final class DropScenes {
    private DropScenes() {}

    public enum Scene {
        CRATE("Drop", 0xFF8A5A2B, 0xFFB07A3E),
        GRAVE("Revenant Horror", 0xFF5E4630, 0xFF3F7A3A),
        COCOON("Tarantula Broodfather", 0xFFEDEDE6, 0xFF9A9A94),
        HELLION("Inferno Demonlord", 0xFFFF7A1A, 0xFFFFD24A),
        HOWL("Sven Packmaster", 0xFFE8E8F0, 0xFF8A8A9A),
        VOID("Voidgloom Seraph", 0xFF2A0A3A, 0xFFB060FF),
        END("The End", 0xFF1A0A2A, 0xFFCC66FF),
        RIFT("The Rift", 0xFF2BD67B, 0xFFB060FF),
        VAMPIRE("Riftstalker Bloodfiend", 0xFF8A0A1A, 0xFFFF4060),
        GEODE("Mining", 0xFF6A6A72, 0xFF55FFFF),
        CATCH("Fishing", 0xFF2A6AC8, 0xFFB8E6FF),
        LAVA("Lava Fishing", 0xFFFF5A1A, 0xFF3A1A10),
        TREASURE("Mythological Ritual", 0xFFE8B030, 0xFF6A4A20),
        HARVEST("The Garden", 0xFF3FAF3F, 0xFFE8D040);

        public final String title;
        public final int main, second;

        Scene(String title, int main, int second) {
            this.title = title;
            this.main = main;
            this.second = second;
        }
    }

    // ------------------------------------------------------------------ which source

    private static final String[] REV = {"revenant", "beheaded horror", "scythe blade", "smite", "shard of the shredded", "warden heart", "snake rune", "undead catalyst", "foul flesh", "severed hand"};
    private static final String[] TARA = {"tarantula", "digested mosquito", "fly swatter", "shriveled wasp", "ensnared snail", "bite rune", "primordial eye", "spider catalyst", "vial of venom", "toxic arrow poison", "bane of arthropods"};
    private static final String[] SVEN = {"overflux capacitor", "grizzly bait", "red claw egg", "couture rune", "hamster wheel", "critical vi", "furball", "wolf tooth"};
    private static final String[] VOID = {"judgement core", "ender slayer", "exceedingly rare ender artifact", "pocket espresso", "handy blood chalice", "etherwarp", "sinful dice", "twilight arrow poison", "endersnake rune", "summoning eye", "soul of the alpha", "void conqueror", "null atom"};
    private static final String[] BLAZE = {"archfiend dice", "high class archfiend", "kelvin inverter", "subzero inverter", "duplex", "fire aspect", "wilson's engineering", "lavatears", "fiery burst rune", "scorched books", "flawed opal", "archfiend dye"};
    private static final String[] RIFT_ITEMS = {"celadon dye"};
    private static final String[] VAMP = {"unfanged vampire", "mcgrubber", "bubba blister", "fang-tastic", "guardian lucky", "the one", "luck of the sea"};
    private static final String[] MINING = {"scatha", "worm membrane", "electron transmitter", "ftx 3070", "robotron reflector", "superlite motor", "control switch", "synthetic heart", "sorrow", "plasma", "volta", "bag of cash", "ghostly boots", "gemstone", "divan", "jade dye", "quick claw", "pickonimbus", "treasurite", "jaderald", "glacite", "umber", "tungsten", "frozen scythe"};
    private static final String[] FISH = {"megalodon", "shark tooth", "shark fin", "great white", "flying fish", "baby yeti", "deep sea orb", "lucky clover core", "radioactive vial", "magma lord", "flash", "thunder shard", "ragnarok", "jawbus", "carmine dye", "phoenix", "squid", "sea emperor"};
    private static final String[] DIANA = {"minos relic", "chimera", "daedalus stick", "crown of greed", "dwarf turtle shelmet", "antique remedies", "crochet tiger plushie", "mythological dye", "griffin feather", "washed-up souvenir", "manticore", "king minos", "sphinx"};
    private static final String[] GARDEN = {"ray of helios", "cropie", "squash", "fermento", "helianthus", "copper dye", "dedication", "harvest harbinger", "jungle key", "fine flour", "pesthunting", "mutant nether wart", "overgrown grass", "green bandana", "spaceman"};

    private static boolean any(String name, String[] keys) {
        for (String k : keys) if (name.contains(k)) return true;
        return false;
    }

    /** Picks the scene from the item, the active slayer quest and where you are. */
    public static Scene pick(String itemName) {
        if (!MiscConfig.dropsPerSource) return Scene.CRATE;
        String n = itemName.toLowerCase(Locale.ROOT);
        String slayer = "", area = "";
        try {
            ScoreboardReader.Board b = ScoreboardReader.read(Minecraft.getInstance());
            if (b != null) {
                StringBuilder all = new StringBuilder();
                for (Component line : b.lines()) all.append(ScoreboardModel.letters(line).toLowerCase(Locale.ROOT)).append('\n');
                String s = all.toString();
                if (s.contains("revenant horror")) slayer = "rev";
                else if (s.contains("tarantula broodfather")) slayer = "tara";
                else if (s.contains("sven packmaster")) slayer = "sven";
                else if (s.contains("voidgloom seraph")) slayer = "void";
                else if (s.contains("inferno demonlord")) slayer = "blaze";
                else if (s.contains("riftstalker bloodfiend")) slayer = "vamp";
                area = s;
            }
        } catch (RuntimeException ignored) {
        }
        // the item says it best
        if (any(n, REV)) return Scene.GRAVE;
        if (any(n, TARA)) return Scene.COCOON;
        if (any(n, SVEN)) return Scene.HOWL;
        if (any(n, BLAZE)) return Scene.HELLION;
        if (any(n, RIFT_ITEMS)) return Scene.RIFT;
        if (any(n, VAMP) && SkyBlockState.inRift) return Scene.VAMPIRE;
        if (any(n, DIANA)) return Scene.TREASURE;
        if (n.contains("summoning eye")) return Scene.END;
        if (any(n, VOID)) return Scene.VOID;
        if (any(n, GARDEN) || SkyBlockState.inGarden) return Scene.HARVEST;
        // then the slayer you are doing
        switch (slayer) {
            case "rev": return Scene.GRAVE;
            case "tara": return Scene.COCOON;
            case "sven": return Scene.HOWL;
            case "void": return Scene.VOID;
            case "blaze": return Scene.HELLION;
            case "vamp": return Scene.VAMPIRE;
            default: break;
        }
        boolean crimson = area.contains("crimson") || area.contains("scarleton") || area.contains("dojo") || area.contains("magma") || area.contains("burning desert")
                || area.contains("blazing volcano") || area.contains("smoldering") || area.contains("plhlegblast");
        if (any(n, FISH)) return crimson ? Scene.LAVA : Scene.CATCH;
        if (any(n, MINING) || area.contains("crystal") || area.contains("mines") || area.contains("mineshaft") || area.contains("glacite")
                || area.contains("jungle temple") || area.contains("goblin") || area.contains("precursor") || area.contains("magma fields")
                || area.contains("royal") || area.contains("cliffside") || area.contains("forge")) return Scene.GEODE;
        if (SkyBlockState.inRift) return Scene.RIFT;
        if (area.contains("the end") || area.contains("dragon's nest") || area.contains("void sepulture") || area.contains("zealot")) return Scene.END;
        return Scene.CRATE;
    }

    public static Scene byName(String s) {
        for (Scene sc : Scene.values()) if (sc.name().equalsIgnoreCase(s)) return sc;
        return Scene.CRATE;
    }

    // ------------------------------------------------------------------ helpers

    private static int alpha(int argb, float a) {
        return ((int) (Math.max(0, Math.min(1, a)) * ((argb >>> 24) & 0xFF)) << 24) | (argb & 0xFFFFFF);
    }

    private static int rgb(int a255, int rgb) {
        return (Math.max(0, Math.min(255, a255)) << 24) | (rgb & 0xFFFFFF);
    }

    private static void rect(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, int c) {
        g.fill(Math.round(x0), Math.round(y0), Math.round(x1), Math.round(y1), c);
    }

    private static void disc(GuiGraphicsExtractor g, float cx, float cy, float r, int c) {
        int ir = Math.round(r);
        for (int dy = -ir; dy <= ir; dy++) {
            int w = (int) Math.round(Math.sqrt(Math.max(0, r * r - dy * dy)));
            g.fill(Math.round(cx) - w, Math.round(cy) + dy, Math.round(cx) + w, Math.round(cy) + dy + 1, c);
        }
    }

    private static void ring(GuiGraphicsExtractor g, float cx, float cy, float r, int thick, int c) {
        int steps = Math.max(24, (int) (r * 4));
        for (int i = 0; i < steps; i++) {
            double a = i * Math.PI * 2 / steps;
            float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r;
            rect(g, x - thick / 2f, y - thick / 2f, x + thick / 2f + 1, y + thick / 2f + 1, c);
        }
    }

    private static void line(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, int w, int c) {
        float dx = x1 - x0, dy = y1 - y0;
        int n = (int) Math.max(Math.abs(dx), Math.abs(dy));
        for (int i = 0; i <= n; i++) {
            float x = x0 + dx * i / Math.max(1, n), y = y0 + dy * i / Math.max(1, n);
            rect(g, x, y, x + w, y + w, c);
        }
    }

    // ------------------------------------------------------------------ sounds of each scene

    /** The tick on each beat of the build-up. */
    static void beat(Scene s, int beat) {
        float p = 0.8f + beat * 0.07f;
        switch (s) {
            case GRAVE -> Drops.sound(de.example.riftkingextras.compat.Sounds.event("block.rooted_dirt.break"), 0.7f + beat * 0.05f, 0.8f);
            case COCOON -> Drops.sound(SoundEvents.SPIDER_STEP, 0.9f + beat * 0.06f, 0.7f);
            case HELLION -> Drops.sound(beat % 2 == 0 ? SoundEvents.BLAZE_SHOOT : SoundEvents.FIRECHARGE_USE, 0.8f + beat * 0.05f, 0.45f);
            case HOWL -> Drops.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f + beat * 0.06f, 0.8f);
            case VOID, END -> Drops.sound(SoundEvents.ENDERMAN_TELEPORT, 0.6f + beat * 0.07f, 0.35f);
            case RIFT, VAMPIRE -> Drops.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f + beat * 0.09f, 0.9f);
            case GEODE -> Drops.sound(de.example.riftkingextras.compat.Sounds.event("block.stone.hit"), 0.7f + beat * 0.06f, 0.9f);
            case CATCH -> Drops.sound(SoundEvents.FISHING_BOBBER_SPLASH, 0.9f + beat * 0.05f, 0.35f);
            case LAVA -> Drops.sound(SoundEvents.LAVA_POP, 0.7f + beat * 0.06f, 0.8f);
            case TREASURE -> Drops.sound(SoundEvents.SHOVEL_FLATTEN, 0.8f + beat * 0.05f, 0.8f);
            case HARVEST -> Drops.sound(SoundEvents.CROP_PLANTED, 0.8f + beat * 0.08f, 0.9f);
            default -> Drops.sound(SoundEvents.NOTE_BLOCK_HAT.value(), p, 0.7f);
        }
        if (beat % 3 == 0) Drops.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.6f + beat * 0.05f, 0.5f);
    }

    /** The sound when it bursts open. */
    static void burst(Scene s) {
        switch (s) {
            case GRAVE -> Drops.sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.9f, 0.5f);
            case COCOON -> Drops.sound(SoundEvents.SPIDER_DEATH, 1.2f, 0.6f);
            case HELLION, LAVA -> Drops.sound(SoundEvents.BLAZE_DEATH, 1.0f, 0.5f);
            case HOWL -> Drops.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 0.8f);
            case VOID, END -> Drops.sound(SoundEvents.ENDER_EYE_DEATH, 0.9f, 0.9f);
            case RIFT, VAMPIRE -> Drops.sound(de.example.riftkingextras.compat.Sounds.event("block.amethyst_block.break"), 0.8f, 1.0f);
            case GEODE -> Drops.sound(de.example.riftkingextras.compat.Sounds.event("block.amethyst_cluster.break"), 0.9f, 1.0f);
            case CATCH -> Drops.sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.1f, 0.6f);
            case TREASURE -> Drops.sound(SoundEvents.CHEST_OPEN, 0.9f, 0.8f);
            case HARVEST -> Drops.sound(SoundEvents.CROP_BREAK, 0.8f, 1.0f);
            default -> Drops.sound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.3f, 0.5f);
        }
    }

    /** The colours of the flying bits after the burst: [debris, glow is the drop colour]. */
    static int debris(Scene s) {
        return switch (s) {
            case GRAVE, TREASURE -> 0x6A4A2A;
            case COCOON, HOWL -> 0xE8E8E0;
            case HELLION, LAVA -> 0xFF7A1A;
            case VOID, END -> 0x3A1050;
            case RIFT -> 0xB060FF;
            case VAMPIRE -> 0xA0101A;
            case GEODE -> 0x7A7A82;
            case CATCH -> 0x6AB8FF;
            case HARVEST -> 0x3FAF3F;
            default -> 0x8A5A2B;
        };
    }

    // ------------------------------------------------------------------ the build-ups

    /**
     * Draws the build-up of a scene around (0, 0). t runs 0..1, glow is the flicker colour (true only at the very
     * end), shake the current shake offset already applied by the caller, crack 0..1 how far it is about to burst.
     */
    static void draw(GuiGraphicsExtractor g, Scene s, float t, long age, int glow, float crack, long seed, int accent) {
        Matrix3x2fStack pose = g.pose();
        switch (s) {
            case GRAVE -> grave(g, pose, t, age, glow, crack);
            case COCOON -> cocoon(g, pose, t, age, glow, crack);
            case HELLION -> hellion(g, pose, t, age, glow, crack, seed);
            case HOWL -> howl(g, pose, t, age, glow, crack);
            case VOID, END -> voidEye(g, pose, t, age, glow, crack, s == Scene.END);
            case RIFT, VAMPIRE -> tear(g, pose, t, age, glow, crack, s == Scene.VAMPIRE);
            case GEODE -> geode(g, pose, t, age, glow, crack);
            case CATCH, LAVA -> bobber(g, pose, t, age, glow, crack, s == Scene.LAVA);
            case TREASURE -> treasure(g, pose, t, age, glow, crack);
            case HARVEST -> harvest(g, pose, t, age, glow, crack);
            default -> crate(g, glow, crack, accent);
        }
    }

    /** A 32 x 28 wooden crate; cracks open with crack 0..1 and the glow comes through. */
    static void crate(GuiGraphicsExtractor g, int glow, float crack, int accent) {
        int w = 32, h = 28, x = -w / 2, y = -h / 2;
        int wood = 0xFF8A5A2B, dark = 0xFF5E3B1A, light = 0xFFB07A3E;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF1E1208);
        g.fill(x, y, x + w, y + h, wood);
        for (int i = 0; i < 4; i++) g.fill(x, y + 3 + i * 7, x + w, y + 4 + i * 7, dark);
        g.fill(x, y, x + 3, y + h, light);
        g.fill(x + w - 3, y, x + w, y + h, light);
        g.fill(x, y, x + w, y + 3, light);
        g.fill(x, y + h - 3, x + w, y + h, light);
        for (int i = 0; i < 24; i++) g.fill(x + 4 + i, y + 3 + i, x + 6 + i, y + 4 + i, dark);
        g.fill(-3, y + h / 2 - 3, 3, y + h / 2 + 3, accent);
        cracks(g, glow, crack, x, y, w, h);
    }

    private static void cracks(GuiGraphicsExtractor g, int glow, float crack, int x, int y, int w, int h) {
        if (crack <= 0) return;
        int c = rgb((int) (crack * 255), glow);
        int n = (int) (crack * 5) + 1;
        int[][] k = {{-10, -8, 6}, {6, -12, 8}, {-14, 4, 5}, {9, 2, 7}, {-2, 8, 6}};
        for (int i = 0; i < n && i < k.length; i++)
            for (int j = 0; j < k[i][2]; j++) {
                int yy = k[i][1] + (j % 2 == 0 ? j / 2 : -j / 3);
                g.fill(k[i][0] + j, yy, k[i][0] + j + 1, yy + 1, c);
            }
        g.fill(x - 4, y - 4, x + w + 4, y + h + 4, rgb((int) (crack * 0x40), glow));
    }

    /** Revenant: a gravestone on a mound, a shovel digs on every beat, light comes up out of the earth. */
    private static void grave(GuiGraphicsExtractor g, Matrix3x2fStack pose, float t, long age, int glow, float crack) {
        // ground and mound
        rect(g, -60, 18, 60, 22, 0xFF3F7A3A);
        rect(g, -60, 22, 60, 34, 0xFF5E4630);
        for (int i = -40; i < 40; i++) {
            float hgt = (float) Math.cos(i / 40.0 * Math.PI / 2) * 6;
            rect(g, i, 18 - hgt, i + 1, 18, 0xFF6A5038);
        }
        // light from the earth
        if (crack > 0) rect(g, -30, 12, 30, 22, rgb((int) (crack * 160), glow));
        // the stone, with a cross
        rect(g, -13, -26, 13, 14, 0xFF2A2A30);
        rect(g, -12, -25, 12, 14, 0xFF8A8A94);
        rect(g, -12, -25, 12, -22, 0xFFA8A8B2);
        rect(g, -1, -20, 2, 2, 0xFF55555E);
        rect(g, -6, -14, 7, -11, 0xFF55555E);
        if (crack > 0.5f) line(g, -8, -18, 4, 8, 1, rgb((int) (crack * 255), glow));
        // shovel: swings into the ground on every beat
        float beatT = (float) (Math.pow(t, 0.6) * 14) % 1f;
        float swing = (float) Math.sin(beatT * Math.PI) * 0.6f;
        pose.pushMatrix();
        pose.translate(30, 10);
        pose.rotate(-0.5f + swing);
        rect(g, -1, -34, 2, -6, 0xFF7A5230);
        rect(g, -5, -6, 6, 6, 0xFFB8B8C0);
        rect(g, -4, 4, 5, 8, 0xFF9A9AA2);
        pose.popMatrix();
        // dirt clods flying from the shovel
        if (beatT < 0.4f && t > 0.15f) {
            for (int i = 0; i < 4; i++) {
                float k = beatT / 0.4f;
                rect(g, 26 + i * 4 + k * 10, 14 - k * 20 + k * k * 18 - i * 2, 29 + i * 4 + k * 10, 17 - k * 20 + k * k * 18 - i * 2, 0xFF6A4A2A);
            }
        }
    }

    /** Tarantula: a cocoon on a thread swings, more silk wraps around it, then it glows from inside. */
    private static void cocoon(GuiGraphicsExtractor g, Matrix3x2fStack pose, float t, long age, int glow, float crack) {
        float sway = (float) Math.sin(age / 380.0) * 0.18f * (1 - crack * 0.6f);
        pose.pushMatrix();
        pose.translate(0, -60);
        pose.rotate(sway);
        rect(g, 0, 0, 1, 42, 0xC0FFFFFF);
        pose.translate(0, 62);
        // the cocoon: an oval
        for (int dy = -20; dy <= 20; dy++) {
            int w = (int) Math.round(Math.sqrt(1 - dy * dy / 400.0) * 13);
            rect(g, -w, dy, w, dy + 1, (dy & 3) == 0 ? 0xFFD8D8D0 : 0xFFEDEDE6);
        }
        // silk wraps: diagonal strands appear over time
        int wraps = (int) (t * 9);
        for (int i = 0; i < wraps; i++) {
            float y0 = -16 + i * 4;
            line(g, -11, y0, 11, y0 + 5, 1, 0xFFFFFFFF);
        }
        // glow from inside
        if (crack > 0) {
            for (int dy = -14; dy <= 14; dy += 2) rect(g, -2, dy, 2, dy + 1, rgb((int) (crack * 255), glow));
            disc(g, 0, 0, 18 + crack * 6, rgb((int) (crack * 0x30), glow));
        }
        pose.popMatrix();
        // little spiders running down other threads
        for (int i = 0; i < 2; i++) {
            float x = i == 0 ? -40 : 44;
            float y = -60 + ((age / 12 + i * 37) % 90);
            rect(g, x, -60, x + 1, y, 0x60FFFFFF);
            rect(g, x - 2, y, x + 3, y + 3, 0xFF1A1A1A);
        }
    }

    /** Inferno Demonlord: a ring of fire spins up faster and faster while two dice tumble in the middle. */
    private static void hellion(GuiGraphicsExtractor g, Matrix3x2fStack pose, float t, long age, int glow, float crack, long seed) {
        float spin = (float) (age / 1000.0 * (1.5 + t * 6));
        int flames = 18;
        for (int i = 0; i < flames; i++) {
            double a = spin + i * Math.PI * 2 / flames;
            float r = 38 + (float) Math.sin(age / 90.0 + i) * 2;
            float x = (float) Math.cos(a) * r, y = (float) Math.sin(a) * r;
            float hgt = 5 + (float) Math.abs(Math.sin(age / 70.0 + i * 1.7)) * 5;
            rect(g, x - 2, y - hgt, x + 2, y, 0xFFFF7A1A);
            rect(g, x - 1, y - hgt * 0.6f, x + 1, y, 0xFFFFD24A);
        }
        disc(g, 0, 0, 30, rgb(0x30 + (int) (crack * 0x50), crack > 0 ? glow : 0xFF5A1A));
        // two dice
        Random r = new Random(seed + age / (long) Math.max(60, 220 - t * 160));
        for (int d = 0; d < 2; d++) {
            pose.pushMatrix();
            pose.translate(d == 0 ? -12 : 12, (float) Math.sin(age / 160.0 + d * 2) * 4);
            pose.rotate((float) (age / 300.0 * (d == 0 ? 1 : -1.3)));
            rect(g, -8, -8, 8, 8, 0xFF2A0A0A);
            rect(g, -7, -7, 7, 7, 0xFFF0E8E0);
            int face = 1 + r.nextInt(6);
            int pip = crack > 0.8f ? (glow | 0xFF000000) : 0xFF8A0A0A;
            int[][] pips = switch (face) {
                case 1 -> new int[][]{{0, 0}};
                case 2 -> new int[][]{{-3, -3}, {3, 3}};
                case 3 -> new int[][]{{-3, -3}, {0, 0}, {3, 3}};
                case 4 -> new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}};
                case 5 -> new int[][]{{-3, -3}, {3, -3}, {0, 0}, {-3, 3}, {3, 3}};
                default -> new int[][]{{-3, -4}, {3, -4}, {-3, 0}, {3, 0}, {-3, 4}, {3, 4}};
            };
            for (int[] p : pips) rect(g, p[0] - 1, p[1] - 1, p[0] + 1, p[1] + 1, pip);
            pose.popMatrix();
        }
    }

    /** Sven: a full moon rises, claw marks rip across it on the beats. */
    private static void howl(GuiGraphicsExtractor g, Matrix3x2fStack pose, float t, long age, int glow, float crack) {
        float rise = Math.min(1f, t / 0.3f);
        float my = 30 - rise * 30;
        disc(g, 0, my, 30, 0x30E8E8F0);
        disc(g, 0, my, 24, 0xFFE8E8F0);
        disc(g, -8, my - 6, 4, 0xFFC8C8D0);
        disc(g, 7, my + 5, 3, 0xFFC8C8D0);
        disc(g, 10, my - 9, 2, 0xFFC8C8D0);
        // claw marks: one set per few beats
        int sets = (int) (Math.max(0, t - 0.3f) / 0.7f * 3.99f);
        for (int s = 0; s < sets; s++) {
            float ox = -14 + s * 10, oy = my - 16 + s * 4;
            for (int k = 0; k < 3; k++) line(g, ox + k * 5, oy, ox + k * 5 + 10, oy + 26, 1, crack > 0 ? rgb(0xFF, glow) : 0xFF2A2A34);
        }
        // the wolf silhouette in front
        rect(g, -50, 30, 50, 34, 0xFF101014);
        rect(g, 16, 14, 34, 30, 0xFF101014);
        rect(g, 30, 6, 40, 18, 0xFF101014);
        rect(g, 34, 2, 37, 7, 0xFF101014);
        rect(g, 39, 10, 46, 14, 0xFF101014);
    }

    /** Voidgloom and the End: a black eye opens slowly; its iris flickers. */
    private static void voidEye(GuiGraphicsExtractor g, Matrix3x2fStack pose, float t, long age, int glow, float crack, boolean end) {
        // orbiting void bits
        for (int i = 0; i < 10; i++) {
            double a = age / 700.0 + i * Math.PI / 5;
            float r = 40 + (float) Math.sin(age / 300.0 + i) * 4;
            rect(g, (float) Math.cos(a) * r - 1.5f, (float) Math.sin(a) * r * 0.6f - 1.5f, (float) Math.cos(a) * r + 1.5f, (float) Math.sin(a) * r * 0.6f + 1.5f, end ? 0xFFCC66FF : 0xFF8A30C8);
        }
        float open = Math.min(1f, Math.max(0.05f, (t - 0.1f) / 0.8f));
        int hh = Math.round(14 * open);
        for (int dx = -26; dx <= 26; dx++) {
            int h = (int) Math.round(Math.sqrt(1 - dx * dx / 676.0) * hh);
            rect(g, dx, -h - 1, dx + 1, h + 1, 0xFF0A0010);
            if (h > 0) rect(g, dx, -h, dx + 1, h, end ? 0xFF2A0A3A : 0xFF1A0624);
        }
        if (hh > 2) {
            disc(g, 0, 0, Math.min(hh, 10), rgb(0xFF, glow));
            disc(g, 0, 0, Math.min(hh, 10) * 0.45f, 0xFF000000);
            rect(g, -3, -Math.min(hh, 10) + 1, -1, -Math.min(hh, 10) + 3, 0xC0FFFFFF);
        }
        if (crack > 0) disc(g, 0, 0, 36, rgb((int) (crack * 0x38), glow));
    }

    /** The Rift (and the vampire slayer): a jagged tear in the air opens wider, its edges glowing. */
    private static void tear(GuiGraphicsExtractor g, Matrix3x2fStack pose, float t, long age, int glow, float crack, boolean blood) {
        float open = Math.min(1f, t * 1.1f);
        int edgeA = blood ? 0xFFFF4060 : 0xFF2BD67B, edgeB = blood ? 0xFF8A0A1A : 0xFFB060FF;
        Random r = new Random(7);
        float prevX = 0;
        for (int y = -46; y <= 46; y += 2) {
            float jag = (r.nextFloat() - 0.5f) * 8;
            float w = (float) Math.cos(y / 46.0 * Math.PI / 2) * (2 + open * 16);
            float wob = (float) Math.sin(age / 200.0 + y / 9.0) * 1.5f;
            float x = jag * 0.5f + wob;
            rect(g, x - w - 2, y, x + w + 2, y + 2, ((age / 120 + y / 2) & 1) == 0 ? edgeA : edgeB);
            rect(g, x - w, y, x + w, y + 2, 0xFF05000A);
            // the inside swirls
            if (w > 3) {
                float sx = x + (float) Math.sin(age / 150.0 + y / 6.0) * (w - 2);
                rect(g, sx - 1, y, sx + 1, y + 2, crack > 0 ? rgb((int) (crack * 255), glow) : 0x80FFFFFF);
            }
            prevX = x;
        }
        // sparks flying off the edges
        for (int i = 0; i < 8; i++) {
            float p = ((age + i * 173) % 900) / 900f;
            float sy = -40 + i * 11;
            rect(g, (i % 2 == 0 ? -1 : 1) * (8 + open * 16 + p * 30), sy - p * 10, (i % 2 == 0 ? -1 : 1) * (8 + open * 16 + p * 30) + 2, sy - p * 10 + 2, rgb((int) ((1 - p) * 255), i % 2 == 0 ? edgeA : edgeB));
        }
    }

    /** Mining: a grey geode; a pickaxe strikes it on the beats and crystal light shows in its cracks. */
    private static void geode(GuiGraphicsExtractor g, Matrix3x2fStack pose, float t, long age, int glow, float crack) {
        for (int dy = -20; dy <= 20; dy++) {
            int w = (int) Math.round(Math.sqrt(1 - dy * dy / 400.0) * 24);
            rect(g, -w, dy, w, dy + 1, (dy / 4 & 1) == 0 ? 0xFF6A6A72 : 0xFF5A5A62);
        }
        rect(g, -14, -14, -8, -8, 0xFF7A7A82);
        rect(g, 6, 4, 14, 10, 0xFF4A4A52);
        cracks(g, glow, crack, -24, -20, 48, 40);
        float beatT = (float) (Math.pow(t, 0.6) * 14) % 1f;
        float swing = beatT < 0.25f ? beatT / 0.25f : 1 - (beatT - 0.25f) / 0.75f;
        pose.pushMatrix();
        pose.translate(34, -24);
        pose.rotate(-0.2f - swing * 0.9f);
        rect(g, -1, 0, 2, 30, 0xFF7A5230);
        rect(g, -12, -3, 13, 2, 0xFF55FFFF);
        rect(g, -13, -1, -10, 4, 0xFF55FFFF);
        rect(g, 11, -1, 14, 4, 0xFF55FFFF);
        pose.popMatrix();
        if (beatT < 0.15f && t > 0.15f) for (int i = 0; i < 5; i++) {
            float k = beatT / 0.15f;
            rect(g, 18 + i * 3 + k * 8, -6 - i * 3 - k * 6, 20 + i * 3 + k * 8, -4 - i * 3 - k * 6, 0xFFFFE070);
        }
    }

    /** Fishing (and lava fishing): a bobber on the waves dips on the beats, ripples spread out. */
    private static void bobber(GuiGraphicsExtractor g, Matrix3x2fStack pose, float t, long age, int glow, float crack, boolean lava) {
        int water = lava ? 0xFFE8501A : 0xFF2A6AC8, deep = lava ? 0xFFB0300A : 0xFF1A4A98, foam = lava ? 0xFFFFD24A : 0xFFB8E6FF;
        for (int x = -70; x < 70; x += 2) {
            float wy = 10 + (float) Math.sin(age / 260.0 + x / 10.0) * 2;
            rect(g, x, wy, x + 2, 40, water);
            rect(g, x, wy + 8, x + 2, 40, deep);
            rect(g, x, wy, x + 2, wy + 1, foam);
        }
        float beatT = (float) (Math.pow(t, 0.6) * 14) % 1f;
        float dip = beatT < 0.3f ? (float) Math.sin(beatT / 0.3f * Math.PI) * 6 : 0;
        float by = 6 + dip + (float) Math.sin(age / 260.0) * 2;
        // ripples
        for (int i = 0; i < 3; i++) {
            float p = (beatT + i / 3f) % 1f;
            float rw = 6 + p * 40;
            rect(g, -rw, 12, -rw + 4, 13, rgb((int) ((1 - p) * 200), foam));
            rect(g, rw - 4, 12, rw, 13, rgb((int) ((1 - p) * 200), foam));
        }
        // line up to the rod
        line(g, 0, by - 6, 60, -60, 1, 0x90FFFFFF);
        rect(g, -3, by - 6, 4, by, 0xFFE8E8E8);
        rect(g, -3, by, 4, by + 4, crack > 0 ? rgb(0xFF, glow) : 0xFFE03030);
        if (crack > 0) disc(g, 0, 14, 20 + crack * 10, rgb((int) (crack * 0x40), glow));
    }

    /** Diana: a dig spot in the grass; a spade digs, a golden chest rises out of the hole. */
    private static void treasure(GuiGraphicsExtractor g, Matrix3x2fStack pose, float t, long age, int glow, float crack) {
        rect(g, -60, 18, 60, 22, 0xFF3F9A3A);
        rect(g, -60, 22, 60, 36, 0xFF6A4A2A);
        // hole
        float rise = Math.max(0, (t - 0.45f) / 0.55f);
        rect(g, -16, 18, 16, 24, 0xFF2A1A0A);
        // chest rising
        float cy = 30 - rise * 26;
        rect(g, -12, cy - 14, 12, Math.min(cy + 4, 22), 0xFF8A5A1A);
        rect(g, -12, cy - 14, 12, cy - 10, 0xFFE8B030);
        rect(g, -2, cy - 10, 2, cy - 5, 0xFFE8B030);
        if (crack > 0) rect(g, -11, cy - 15, 11, cy - 13, rgb((int) (crack * 255), glow));
        // the red X before the chest shows
        if (rise < 0.3f) {
            line(g, -6, 14, 6, 20, 1, 0xFFD02020);
            line(g, 6, 14, -6, 20, 1, 0xFFD02020);
        }
        // spade
        float beatT = (float) (Math.pow(t, 0.6) * 14) % 1f;
        pose.pushMatrix();
        pose.translate(-32, 8);
        pose.rotate(0.5f - (float) Math.sin(beatT * Math.PI) * 0.6f);
        rect(g, -1, -32, 2, -6, 0xFF7A5230);
        rect(g, -5, -6, 6, 5, 0xFFE8B030);
        pose.popMatrix();
        // sparkles around
        for (int i = 0; i < 6; i++) {
            float p = ((age + i * 211) % 1100) / 1100f;
            float sx = -30 + i * 12, sy = 10 - p * 30;
            rect(g, sx, sy, sx + 2, sy + 2, rgb((int) ((1 - p) * 255), 0xFFE070));
        }
    }

    /** The Garden: a seed sprouts and grows on every beat into a big plant with a glowing bud. */
    private static void harvest(GuiGraphicsExtractor g, Matrix3x2fStack pose, float t, long age, int glow, float crack) {
        rect(g, -50, 24, 50, 28, 0xFF5E3A1A);
        for (int x = -50; x < 50; x += 4) rect(g, x, 22, x + 2, 24, 0xFF4A2A10);
        float grow = Math.min(1f, t * 1.15f);
        int hgt = Math.round(4 + grow * 46);
        float sway = (float) Math.sin(age / 400.0) * 2;
        rect(g, -1 + sway * 0.3f, 24 - hgt, 2 + sway * 0.3f, 24, 0xFF2A8A2A);
        int leaves = (int) (grow * 5);
        for (int i = 0; i < leaves; i++) {
            float ly = 20 - i * 9;
            boolean left = i % 2 == 0;
            rect(g, left ? -12 + sway : 2 + sway, ly - 3, left ? -1 + sway : 13 + sway, ly, 0xFF3FAF3F);
            rect(g, left ? -10 + sway : 4 + sway, ly - 4, left ? -4 + sway : 10 + sway, ly - 3, 0xFF5FCF5F);
        }
        float budY = 24 - hgt;
        disc(g, sway * 0.3f, budY - 4, 4 + grow * 3, crack > 0 ? rgb(0xFF, glow) : 0xFFE8D040);
        if (crack > 0) disc(g, sway * 0.3f, budY - 4, 14 + crack * 8, rgb((int) (crack * 0x40), glow));
        // little bees/pests flying around
        for (int i = 0; i < 3; i++) {
            double a = age / 500.0 * (i + 1) + i;
            rect(g, (float) Math.cos(a) * 30 - 1, (float) Math.sin(a * 1.3) * 14 - 10, (float) Math.cos(a) * 30 + 2, (float) Math.sin(a * 1.3) * 14 - 8, 0xFFE8D040);
        }
    }
}
