package de.example.riftkingextras;

import static de.example.riftkingextras.CapeArt.fbm;
import static de.example.riftkingextras.CapeArt.grad;
import static de.example.riftkingextras.CapeArt.hash;
import static de.example.riftkingextras.CapeArt.mix;
import static de.example.riftkingextras.CapeArt.screen;
import static de.example.riftkingextras.CapeArt.shade;
import static de.example.riftkingextras.CapeArt.smooth;

/**
 * The high resolution MelonClient cosmetics (wings, auras, orbiting things, balloons, hats, footprints), painted in
 * code like {@link CapeArt}: pictures with transparency that are drawn on flat quads in the world.
 * Pure math, no Minecraft classes, so the previews are made with the same code.
 */
public final class CosmeticArt {
    private CosmeticArt() {}

    public enum Kind {
        WINGS(512, 512), AURA(512, 512), ORBIT(256, 256), BALLOON(256, 384), HAT(512, 512), PRINT(128, 256), PET(256, 256), BACK(256, 512), OVERHEAD(256, 192);
        final int w, h;

        Kind(int w, int h) {
            this.w = w;
            this.h = h;
        }
    }

    /** One cosmetic: name, kind, painting style, palette; mount says how a hat sits (halo, band, ears). */
    public record Design(String name, Kind kind, int style, int[] pal, int mount) {}

    // wing styles
    static final int FEATHER = 0, MEMBRANE = 1, BUTTERFLY = 2, FAIRY = 3, CRYSTAL = 4, NEON = 5, MECH = 6, LEAF = 7,
            GALAXY = 8, SKELETON = 9, FLAME = 10, OWL = 11, PEACOCK = 12, MOTH = 13, MORPHO = 14;
    // hat mounts
    public static final int HALO = 0, BAND = 1, EARS = 2;

    private static Design w(String n, int style, int... pal) {
        return new Design(n, Kind.WINGS, style, pal, 0);
    }

    private static Design a(String n, int style, int... pal) {
        return new Design(n, Kind.AURA, style, pal, 0);
    }

    private static Design o(String n, int style, int... pal) {
        return new Design(n, Kind.ORBIT, style, pal, 0);
    }

    private static Design b(String n, int style, int... pal) {
        return new Design(n, Kind.BALLOON, style, pal, 0);
    }

    private static Design h(String n, int mount, int style, int... pal) {
        return new Design(n, Kind.HAT, style, pal, mount);
    }

    private static Design p(String n, int style, int... pal) {
        return new Design(n, Kind.PRINT, style, pal, 0);
    }

    private static final Design[] BASE_WINGS = {
            w("Angel", FEATHER, 0xFFFFFF, 0xF2F0EA, 0xD8D4CC, 0xFFFFFF),
            w("Archangel", FEATHER, 0xFFFFFF, 0xFFF4D8, 0xE8C060, 0xFFE080),
            w("Fallen Angel", FEATHER, 0x2A2A30, 0x1A1A20, 0x0A0A0E, 0x50505A),
            w("Raven", FEATHER, 0x141820, 0x0E1218, 0x2A3A6A, 0x3A5AA0),
            w("Phoenix", FLAME, 0xFFF0A0, 0xFFB000, 0xFF4A00, 0xC01000),
            w("Ice Phoenix", FLAME, 0xFFFFFF, 0xB8F0FF, 0x3AA8FF, 0x1A3AC0),
            w("Owl", OWL, 0xE8D8B8, 0xB08A5A, 0x6A4A2A, 0x3A2A18),
            w("Peacock", PEACOCK, 0x1A6A5A, 0x2AA88A, 0x1A3AA0, 0xE8C040),
            w("Galaxy", GALAXY, 0x05030F, 0x3A1A7A, 0xD65CFF, 0x5CC8FF),
            w("Melon", FEATHER, 0x2BD67B, 0x1A9A50, 0xFF5A6E, 0xC8FFD8),
            w("Amethyst", CRYSTAL, 0xE6C8FF, 0x9A5CE0, 0x4A1A8A, 0xFFFFFF),
            w("Diamond", CRYSTAL, 0xE8FFFF, 0x7AE8F0, 0x1A8AA0, 0xFFFFFF),
            w("Neon Melon", NEON, 0x2BD67B, 0x7DFFB0, 0x2BD67B, 0xFFFFFF),
            w("Neon Rift", NEON, 0xA070FF, 0xFF6BD5, 0xA070FF, 0xFFFFFF),
            w("Steel", MECH, 0xD8DEE6, 0x8A929C, 0x3A4048, 0xFFFFFF),
            w("Golden Mech", MECH, 0xFFF0B0, 0xE0A830, 0x6A4A10, 0xFFFFFF),
            w("Spring Leaves", LEAF, 0xB8F080, 0x5AB040, 0x2A6A20, 0xE8FFB0),
            w("Autumn Leaves", LEAF, 0xFFD060, 0xF08030, 0xA03A10, 0xFFE8A0),
            w("Dragon", MEMBRANE, 0x3A8A3A, 0x1A5A2A, 0x0E2A14, 0xD8E8A0),
            w("Red Dragon", MEMBRANE, 0xE04030, 0x8A1A14, 0x3A0A08, 0xFFD0A0),
            w("Ender Dragon", MEMBRANE, 0x4A2A6A, 0x20102E, 0x0A0610, 0xE070FF),
            w("Bat", MEMBRANE, 0x5A4A42, 0x3A2E2A, 0x1A1412, 0xA08A7A),
            w("Demon", MEMBRANE, 0xC0202A, 0x40080C, 0x14040A, 0xFF8040),
            w("Monarch", BUTTERFLY, 0xFF9A20, 0xE05A10, 0x14100E, 0xFFFFFF),
            w("Blue Morpho", MORPHO, 0x60E0FF, 0x1A5AE0, 0x0A0A18, 0xFFFFFF),
            w("Luna Moth", MOTH, 0xD8FFC8, 0x9AE0A0, 0xE8C060, 0x6A3A2A),
            w("Fairy", FAIRY, 0xC8F0FF, 0xFFC8F0, 0xFFFFFF, 0xB0A0FF),
            w("Bone", SKELETON, 0xF4EEDC, 0xC8BEA4, 0x6A604A, 0xFFFFFF),
    };

    // aura styles
    static final int RUNES = 0, FIRE_RING = 1, FROST = 2, PETALS = 3, GALAXY_DISC = 4, VORTEX = 5, LIGHTNING = 6, HEXES = 7,
            SUNRAYS = 8, MOONS = 9, GEARS = 10, RIPPLES = 11, BUBBLES = 12, RAINBOW = 13, COINS = 14, STARS = 15, SMOKE = 16,
            LEAVES_RING = 17, MELON_RING = 18, COMPASS = 19, CRYSTAL_RING = 20, MANDALA = 21;

    private static final Design[] BASE_AURAS = {
            a("Golden Circle", RUNES, 0xFFE080, 0xE8B030, 0xFFF4C0, 0x6A4A10),
            a("Arcane Circle", RUNES, 0x7AE0FF, 0x2F7AFF, 0xE8FFFF, 0x0A2A6A),
            a("Blood Circle", RUNES, 0xFF5A4A, 0xB01020, 0xFFD0C0, 0x3A0408),
            a("Rift Circle", RUNES, 0xC08AFF, 0x7A3AFF, 0xF0E0FF, 0x2A0A5A),
            a("Flame Ring", FIRE_RING, 0xFFF0A0, 0xFFB000, 0xFF4A00, 0x8A0A00),
            a("Soul Flame Ring", FIRE_RING, 0xE0FFF8, 0x2BFFD0, 0x007A6A, 0x00302A),
            a("Frost", FROST, 0xFFFFFF, 0xB8F0FF, 0x4AB0FF, 0x1A4AA0),
            a("Sakura", PETALS, 0xFFE0EA, 0xFF9AB8, 0xFF5A8A, 0xFFFFFF),
            a("Galaxy", GALAXY_DISC, 0xD65CFF, 0x5CC8FF, 0xFFFFFF, 0x1A0A3A),
            a("Void Vortex", VORTEX, 0x8A4FD8, 0x2A1050, 0xE0B0FF, 0x000000),
            a("Ocean Vortex", VORTEX, 0x3AC8FF, 0x0A3A6A, 0xE8FFFF, 0x000000),
            a("Thunder", LIGHTNING, 0xFFFFFF, 0x9AD8FF, 0x4A8AFF, 0xFFFFFF),
            a("Hex Shield", HEXES, 0x2FC9FF, 0x0A4A8A, 0xE8FFFF, 0x000000),
            a("Sun", SUNRAYS, 0xFFF4B0, 0xFFC030, 0xFF8000, 0xFFFFFF),
            a("Moon Phases", MOONS, 0xF4F0E0, 0xB8C0D8, 0x3A4A7A, 0xFFFFFF),
            a("Clockwork", GEARS, 0xE8C060, 0xA07020, 0x4A3010, 0xFFF0B0),
            a("Ripples", RIPPLES, 0xC8F4FF, 0x5AC0F0, 0x1A6AA0, 0xFFFFFF),
            a("Toxic", BUBBLES, 0xC8FF3A, 0x4AC010, 0x0A3A04, 0xFFFFFF),
            a("Rainbow", RAINBOW, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF),
            a("Treasure", COINS, 0xFFE070, 0xE0A020, 0x8A5A10, 0xFFFFFF),
            a("Starfall", STARS, 0xFFFFFF, 0xFFE8A0, 0x8AB0FF, 0xFFFFFF),
            a("Shadow", SMOKE, 0x000000, 0x140E1C, 0x6A4A8A, 0x000000),
            a("Nature", LEAVES_RING, 0xB8F080, 0x4AA040, 0x1A5A1A, 0xFFF0A0),
            a("Melon", MELON_RING, 0x2BD67B, 0x0E7A3A, 0xFF5A6E, 0x1A0A0A),
            a("Compass", COMPASS, 0xF4E8C8, 0xC8A060, 0x6A4A20, 0xE03030),
    };

    // orbit styles
    static final int O_STAR = 0, O_HEART = 1, O_MELON = 2, O_SHARD = 3, O_MOON = 4, O_WISP = 5, O_FLAKE = 6, O_BUTTERFLY = 7,
            O_NOTE = 8, O_COIN = 9, O_ORB = 10, O_LEAF = 11, O_BUBBLE = 12, O_GEM = 13, O_PLANET = 14, O_EYE = 15;

    private static final Design[] BASE_ORBITS = {
            o("Glowing Stars", O_STAR, 0xFFF4B0, 0xFFC030, 0xFFFFFF, 0xFFE070),
            o("Hearts", O_HEART, 0xFF6A8A, 0xD0204A, 0xFFFFFF, 0xFF9AB0),
            o("Melon Slices", O_MELON, 0x2BD67B, 0x0E7A3A, 0xFF5A6E, 0x1A0A0A),
            o("Rift Shards", O_SHARD, 0xE0B0FF, 0x8A4FD8, 0x3A1A6A, 0xFFFFFF),
            o("Moons", O_MOON, 0xF4F0D8, 0xB8B4A0, 0x6A6A70, 0xFFFFFF),
            o("Flame Wisps", O_WISP, 0xFFF0A0, 0xFF9A00, 0xD02000, 0xFFFFFF),
            o("Snowflakes", O_FLAKE, 0xFFFFFF, 0xC8F0FF, 0x7AC8FF, 0xFFFFFF),
            o("Butterflies", O_BUTTERFLY, 0x60E0FF, 0x1A5AE0, 0x0A0A18, 0xFFFFFF),
            o("Music Notes", O_NOTE, 0xFFFFFF, 0x7AE0FF, 0xFF8AD8, 0xFFFFFF),
            o("Gold Coins", O_COIN, 0xFFF0A0, 0xE8B030, 0x8A5A10, 0xFFFFFF),
            o("Soul Orbs", O_ORB, 0xE0FFF8, 0x2BFFD0, 0x007A6A, 0xFFFFFF),
            o("Leaves", O_LEAF, 0xB8F080, 0x4AA040, 0x1A5A1A, 0xFFF0A0),
            o("Bubbles", O_BUBBLE, 0xC8F4FF, 0x5AC0F0, 0xFFFFFF, 0xFF9AD8),
            o("Emeralds", O_GEM, 0xB8FFD8, 0x2BD67B, 0x0A5A30, 0xFFFFFF),
            o("Planets", O_PLANET, 0xFFC08A, 0xD06A3A, 0xE8D8A0, 0xFFFFFF),
            o("Watcher Eyes", O_EYE, 0xF4F4F0, 0x8A4FD8, 0x0A0A0A, 0xFFFFFF),
    };

    // balloon styles
    static final int B_ROUND = 0, B_HEART = 1, B_STAR = 2, B_MELON = 3, B_STRIPES = 4, B_GALAXY = 5, B_FOIL = 6;

    private static final Design[] BASE_BALLOONS = {
            b("Red", B_ROUND, 0xFF4A4A, 0xC01020, 0x600810, 0xFFFFFF),
            b("Blue", B_ROUND, 0x5AA8FF, 0x1A5AE0, 0x0A2A6A, 0xFFFFFF),
            b("Green", B_ROUND, 0x6AE08A, 0x1AA040, 0x0A5020, 0xFFFFFF),
            b("Purple", B_ROUND, 0xC08AFF, 0x7A3AE0, 0x3A107A, 0xFFFFFF),
            b("Heart", B_HEART, 0xFF7A9A, 0xE0204A, 0x700A20, 0xFFFFFF),
            b("Gold Star", B_STAR, 0xFFF0A0, 0xE8B030, 0x8A5A10, 0xFFFFFF),
            b("Melon", B_MELON, 0x6AE08A, 0x1A9A40, 0x0A4A1A, 0xFFFFFF),
            b("Rainbow", B_STRIPES, 0xFF4A4A, 0xFFC030, 0x4AD070, 0x3A8AFF),
            b("Galaxy", B_GALAXY, 0x3A1A7A, 0xD65CFF, 0x0A0418, 0x5CC8FF),
            b("Silver Foil", B_FOIL, 0xF0F4F8, 0xA0A8B4, 0x5A6270, 0xFFFFFF),
            b("Gold Foil", B_FOIL, 0xFFF4C0, 0xE0A830, 0x7A5010, 0xFFFFFF),
            b("Pink", B_ROUND, 0xFFB0D8, 0xF060A8, 0x902060, 0xFFFFFF),
    };

    // hat styles
    static final int H_RING = 0, H_THORN = 1, H_CROWN = 2, H_FLOWERS = 3, H_LAUREL = 4, H_ICE = 5, H_MELONCROWN = 6,
            H_CAT = 7, H_FOX = 8, H_BUNNY = 9, H_HORNS = 10, H_ANTLERS = 11, H_NEONRING = 12;

    private static final Design[] BASE_HATS = {
            h("Golden Halo", HALO, H_RING, 0xFFF4C0, 0xE8B030, 0x8A5A10, 0xFFE080),
            h("Angel Halo", HALO, H_RING, 0xFFFFFF, 0xE8F0FF, 0xA0B0D0, 0xFFFFFF),
            h("Neon Halo", HALO, H_NEONRING, 0x2BD67B, 0x7DFFB0, 0x2BD67B, 0xFFFFFF),
            h("Rift Halo", HALO, H_NEONRING, 0xA070FF, 0xFF6BD5, 0xA070FF, 0xFFFFFF),
            h("Thorn Halo", HALO, H_THORN, 0x5A3A2A, 0x3A2418, 0x1A100A, 0xE04040),
            h("Royal Crown", BAND, H_CROWN, 0xFFF0B0, 0xE8B030, 0x7A5010, 0xE02040),
            h("Ice Crown", BAND, H_ICE, 0xFFFFFF, 0xB8F0FF, 0x4AA8E0, 0xFFFFFF),
            h("Flower Crown", BAND, H_FLOWERS, 0xFFB0C8, 0xFFE070, 0x4AA040, 0xFFFFFF),
            h("Laurel Wreath", BAND, H_LAUREL, 0xFFF0A0, 0xD8A830, 0x7A5A10, 0xFFFFFF),
            h("Melon Crown", BAND, H_MELONCROWN, 0x2BD67B, 0x0E7A3A, 0xFF5A6E, 0xFFFFFF),
            h("Cat Ears", EARS, H_CAT, 0x3A3A40, 0x202024, 0xFFA0B8, 0xFFFFFF),
            h("Fox Ears", EARS, H_FOX, 0xF08A30, 0xB0501A, 0xFFF4E8, 0x2A1A10),
            h("Bunny Ears", EARS, H_BUNNY, 0xF8F8F8, 0xD8D8DC, 0xFFB0C8, 0xFFFFFF),
            h("Devil Horns", EARS, H_HORNS, 0xE03030, 0x801010, 0x300408, 0xFFB0A0),
            h("Antlers", EARS, H_ANTLERS, 0xC8A880, 0x8A6A4A, 0x4A3420, 0xFFF0D8),
    };

    // pet styles (little floating buddies)
    static final int PET_BLOB = 0, PET_GHOST = 1, PET_SLIME = 2, PET_BAT = 3, PET_DRONE = 4, PET_JELLY = 5, PET_CLOUD = 6, PET_STAR = 7,
            PET_CAT = 8, PET_BUNNY = 9, PET_PENGUIN = 10, PET_DRAGON = 11, PET_OWL = 12, PET_MELON = 13, PET_BEE = 14, PET_UFO = 15, PET_FISH = 16;

    private static Design pet(String n, int style, int... pal) {
        return new Design(n, Kind.PET, style, pal, 0);
    }

    private static final Design[] BASE_PETS = {
            pet("Melon Buddy", PET_MELON, 0x2BD67B, 0x0E7A3A, 0xFF5A6E, 0x1A1A1A),
            pet("Ghosty", PET_GHOST, 0xF4F8FF, 0xB8C4E0, 0xFFB0C8, 0x1A1A2A),
            pet("Slimey", PET_SLIME, 0x7AE07A, 0x3AA040, 0xC8FFC8, 0x0A2A0A),
            pet("Batty", PET_BAT, 0x4A3A5A, 0x2A1E36, 0xFF8AC0, 0x101018),
            pet("Drone", PET_DRONE, 0xD8E0E8, 0x7A8490, 0x2FC9FF, 0x101418),
            pet("Jelly", PET_JELLY, 0xC8A8FF, 0x8A5AE0, 0xFFD8F8, 0x2A1A4A),
            pet("Cloudy", PET_CLOUD, 0xFFFFFF, 0xC8D8E8, 0xFFC0D0, 0x2A3040),
            pet("Starling", PET_STAR, 0xFFE070, 0xE0A020, 0xFFF8D0, 0x3A2A0A),
            pet("Kitty", PET_CAT, 0xF0A050, 0xB06A2A, 0xFFE0C8, 0x2A1A0A),
            pet("Bun", PET_BUNNY, 0xF8F4F0, 0xD0C8C0, 0xFFB0C8, 0x2A2020),
            pet("Pingu", PET_PENGUIN, 0x2A3040, 0x141820, 0xF8F8F8, 0x0A0A0A),
            pet("Drake", PET_DRAGON, 0x6AD06A, 0x2A8A3A, 0xFFE070, 0x0A1A0A),
            pet("Hoot", PET_OWL, 0xA07850, 0x6A4A2A, 0xF0D8A8, 0x1A120A),
            pet("Buzz", PET_BEE, 0xFFD030, 0x1A1A1A, 0xE8F8FF, 0x1A1A1A),
            pet("Saucer", PET_UFO, 0xB8C0D0, 0x6A7484, 0x7AFFB0, 0x101418),
            pet("Bubbles", PET_FISH, 0xFF9A40, 0xE05A10, 0xFFFFFF, 0x1A0A00),
            pet("Blobby", PET_BLOB, 0x7AC8FF, 0x3A7AE0, 0xFFFFFF, 0x0A1A3A),
    };

    // back items
    static final int K_SWORD = 0, K_KATANA = 1, K_GREATSWORD = 2, K_BOW = 3, K_SHIELD = 4, K_STAFF = 5, K_SCYTHE = 6, K_GUITAR = 7,
            K_BACKPACK = 8, K_JETPACK = 9, K_SPEAR = 10, K_AXE = 11, K_ROUNDSHIELD = 12;

    private static Design k(String n, int style, int... pal) {
        return new Design(n, Kind.BACK, style, pal, 0);
    }

    private static final Design[] BASE_BACKS = {
            k("Knight Sword", K_SWORD, 0xE8EEF4, 0x9AA4B0, 0x5A3A20, 0xE8C060),
            k("Katana", K_KATANA, 0xF4F8FC, 0xB0BAC4, 0x1A1A1E, 0xC02030),
            k("Greatsword", K_GREATSWORD, 0xD8E0E8, 0x7A8490, 0x3A2414, 0x9A5CE0),
            k("Hunter Bow", K_BOW, 0xC8925A, 0x8A5A2A, 0x3A2414, 0xF0F0F0),
            k("Knight Shield", K_SHIELD, 0x2A5AC0, 0xD8DEE6, 0xE8C060, 0xFFFFFF),
            k("Wizard Staff", K_STAFF, 0x8A5A2A, 0x5A3A1A, 0x7AE0FF, 0xFFFFFF),
            k("Reaper Scythe", K_SCYTHE, 0xD0D8E0, 0x6A7480, 0x2A1E16, 0x8A4FD8),
            k("Guitar", K_GUITAR, 0xE07A30, 0x8A3A10, 0x2A1A10, 0xF4E8D0),
            k("Backpack", K_BACKPACK, 0x4A8A3A, 0x2A5A20, 0x6A4A2A, 0xE8C060),
            k("Jetpack", K_JETPACK, 0xD8DEE6, 0x7A8490, 0x2A3038, 0xFF8A20),
            k("Spear", K_SPEAR, 0xE8EEF4, 0x9AA4B0, 0x6A4A2A, 0xC02030),
            k("Battle Axe", K_AXE, 0xD8E0E8, 0x7A8490, 0x4A3018, 0xE8C060),
            k("Melon Shield", K_ROUNDSHIELD, 0x2BD67B, 0x0E7A3A, 0x6A4A2A, 0xFF5A6E),
    };

    // things above your head
    static final int OH_RAIN = 0, OH_SNOW = 1, OH_STORM = 2, OH_SUN = 3, OH_MOON = 4, OH_RAINBOW = 5, OH_HEART = 6, OH_THOUGHT = 7;

    private static Design oh(String n, int style, int... pal) {
        return new Design(n, Kind.OVERHEAD, style, pal, 0);
    }

    private static final Design[] BASE_OVERHEADS = {
            oh("Rain Cloud", OH_RAIN, 0xD8DEE6, 0x8A94A0, 0x5AB0FF, 0x4A5260),
            oh("Snow Cloud", OH_SNOW, 0xFFFFFF, 0xC8D8E8, 0xFFFFFF, 0x7A8A9A),
            oh("Thunder Cloud", OH_STORM, 0x6A7280, 0x2A3038, 0xFFF07A, 0x14181C),
            oh("Little Sun", OH_SUN, 0xFFF4B0, 0xFFC030, 0xFF8A00, 0xFFFFFF),
            oh("Night Moon", OH_MOON, 0xF4F0D8, 0xB8B4A0, 0xFFFFFF, 0x6A6A70),
            oh("Rainbow", OH_RAINBOW, 0xFFFFFF, 0xD8E4EE, 0xFFFFFF, 0xFFFFFF),
            oh("Love Cloud", OH_HEART, 0xFFE0EA, 0xFFA8C0, 0xFF4A7A, 0xD02050),
            oh("Thinking", OH_THOUGHT, 0xFFFFFF, 0xC8CCD4, 0x3A3A44, 0xFFFFFF),
    };

    static final int P_PAW = 0, P_BOOT = 1, P_MELON = 2, P_HEART = 3, P_FLAME = 4, P_STAR = 5;

    private static final Design[] BASE_PRINTS = {
            p("Paws", P_PAW, 0x2A1E14, 0x2A1E14, 0x2A1E14, 0x2A1E14),
            p("Boots", P_BOOT, 0x2A1E14, 0x3A2A1A, 0x2A1E14, 0x2A1E14),
            p("Melon Steps", P_MELON, 0x2BD67B, 0x0E7A3A, 0xFF5A6E, 0x1A0A0A),
            p("Hearts", P_HEART, 0xFF6A8A, 0xD0204A, 0xFFFFFF, 0xFF9AB0),
            p("Flames", P_FLAME, 0xFFF0A0, 0xFF9A00, 0xD02000, 0xFFFFFF),
            p("Stars", P_STAR, 0xFFF4B0, 0xFFC030, 0xFFFFFF, 0xFFE070),
    };

    // ------------------------------------------------------------------ generated designs (the base ones first, so saved choices stay)

    public static final Design[] WINGS = gen(BASE_WINGS, Kind.WINGS, 80,
            new int[]{FEATHER, FLAME, MEMBRANE, BUTTERFLY, MORPHO, FAIRY, CRYSTAL, NEON, MECH, LEAF, GALAXY, SKELETON, OWL, PEACOCK, MOTH},
            new String[]{"Wings", "Phoenix", "Dragon", "Butterfly", "Morpho", "Fairy", "Crystal Wings", "Neon Wings", "Mech Wings", "Leaf Wings",
                    "Cosmic Wings", "Bone Wings", "Owl", "Peacock", "Moth"});
    public static final Design[] AURAS = gen(BASE_AURAS, Kind.AURA, 80,
            new int[]{RUNES, FIRE_RING, FROST, PETALS, GALAXY_DISC, VORTEX, LIGHTNING, HEXES, SUNRAYS, MOONS, GEARS, RIPPLES, BUBBLES, COINS,
                    STARS, SMOKE, LEAVES_RING, COMPASS, CRYSTAL_RING, MANDALA},
            new String[]{"Circle", "Flame Ring", "Frost", "Petals", "Galaxy", "Vortex", "Thunder", "Hex Shield", "Sun", "Moons", "Clockwork",
                    "Ripples", "Bubbles", "Treasure", "Starfall", "Shadow", "Wreath", "Compass", "Crystal Ring", "Mandala"});
    public static final Design[] HATS = gen(BASE_HATS, Kind.HAT, 60,
            new int[]{H_RING, H_NEONRING, H_THORN, H_CROWN, H_ICE, H_FLOWERS, H_LAUREL, H_CAT, H_FOX, H_BUNNY, H_HORNS, H_ANTLERS},
            new String[]{"Halo", "Neon Halo", "Thorn Halo", "Crown", "Frost Crown", "Flower Crown", "Wreath", "Cat Ears", "Fox Ears",
                    "Bunny Ears", "Horns", "Antlers"});
    public static final Design[] ORBITS = gen(BASE_ORBITS, Kind.ORBIT, 60,
            new int[]{O_STAR, O_HEART, O_SHARD, O_MOON, O_WISP, O_FLAKE, O_BUTTERFLY, O_NOTE, O_COIN, O_ORB, O_LEAF, O_BUBBLE, O_GEM, O_PLANET, O_EYE},
            new String[]{"Stars", "Hearts", "Shards", "Moons", "Wisps", "Snowflakes", "Butterflies", "Notes", "Coins", "Orbs", "Leaves",
                    "Bubbles", "Gems", "Planets", "Eyes"});
    public static final Design[] BALLOONS = gen(BASE_BALLOONS, Kind.BALLOON, 40,
            new int[]{B_ROUND, B_ROUND, B_ROUND, B_HEART, B_STAR, B_ROUND, B_STRIPES, B_GALAXY, B_FOIL, B_MELON},
            new String[]{"Balloon", "Balloon", "Balloon", "Heart", "Star", "Balloon", "Stripes", "Galaxy Balloon", "Foil", "Melon Balloon"});
    public static final Design[] PETS = gen(BASE_PETS, Kind.PET, 51,
            new int[]{PET_BLOB, PET_GHOST, PET_SLIME, PET_BAT, PET_DRONE, PET_JELLY, PET_CLOUD, PET_STAR, PET_CAT, PET_BUNNY, PET_PENGUIN,
                    PET_DRAGON, PET_OWL, PET_MELON, PET_BEE, PET_UFO, PET_FISH},
            new String[]{"Blob", "Ghost", "Slime", "Bat", "Drone", "Jelly", "Cloud", "Star", "Cat", "Bunny", "Penguin", "Dragon", "Owl",
                    "Melon", "Bee", "Saucer", "Fish"});
    public static final Design[] BACKS = gen(BASE_BACKS, Kind.BACK, 52,
            new int[]{K_SWORD, K_KATANA, K_GREATSWORD, K_BOW, K_SHIELD, K_STAFF, K_SCYTHE, K_GUITAR, K_BACKPACK, K_JETPACK, K_SPEAR, K_AXE, K_ROUNDSHIELD},
            new String[]{"Sword", "Katana", "Greatsword", "Bow", "Shield", "Staff", "Scythe", "Guitar", "Backpack", "Jetpack", "Spear", "Axe",
                    "Round Shield"});
    public static final Design[] OVERHEADS = gen(BASE_OVERHEADS, Kind.OVERHEAD, 24,
            new int[]{OH_RAIN, OH_SNOW, OH_STORM, OH_SUN, OH_MOON, OH_HEART, OH_THOUGHT},
            new String[]{"Rain Cloud", "Snow Cloud", "Storm", "Sun", "Moon", "Love Cloud", "Thought"});
    public static final Design[] PRINTS = gen(BASE_PRINTS, Kind.PRINT, 30,
            new int[]{P_PAW, P_BOOT, P_MELON, P_HEART, P_FLAME, P_STAR},
            new String[]{"Paws", "Boots", "Melon Steps", "Heart Steps", "Flame Steps", "Star Steps"});

    private static Design[] gen(Design[] base, Kind kind, int n, int[] styles, String[] nouns) {
        java.util.List<Design> out = new java.util.ArrayList<>(java.util.Arrays.asList(base));
        java.util.Set<String> names = new java.util.HashSet<>();
        for (Design b : base) names.add(b.name);
        int made = 0;
        for (int k = 0; made < n && k < n * 4; k++) {
            int si = k % styles.length, round = k / styles.length;
            int st = styles[si];
            int pi = Math.floorMod(si * 7 + round * 11 + kind.ordinal() * 5, CapeArt.PALS.length);
            String name = CapeArt.PAL_NAMES[pi] + " " + nouns[si];
            if (names.contains(name)) continue;
            names.add(name);
            int[] g = CapeArt.PALS[pi], g2 = CapeArt.PALS[(pi + 13) % CapeArt.PALS.length];
            int mount = kind != Kind.HAT ? 0 : st == H_RING || st == H_NEONRING || st == H_THORN ? HALO
                    : st == H_CROWN || st == H_ICE || st == H_FLOWERS || st == H_LAUREL || st == H_MELONCROWN ? BAND : EARS;
            out.add(new Design(name, kind, st, pal(kind, st, g, g2), mount));
            made++;
        }
        return out.toArray(new Design[0]);
    }

    /** A colour set (darkest, dark, bright, light) put in the order a style expects; g2 is a second set for accents. */
    private static int[] pal(Kind kind, int st, int[] g, int[] g2) {
        int d = g[0], m = g[1], b = g[2], l = g[3], W = 0xFFFFFF;
        switch (kind) {
            case WINGS -> {
                return switch (st) {
                    case FEATHER -> new int[]{l, mix(l, b, 0.5), b, l};
                    case FLAME, MOTH, OWL -> new int[]{l, b, m, d};
                    case MEMBRANE -> new int[]{b, m, d, l};
                    case BUTTERFLY -> new int[]{b, m, d, W};
                    case MORPHO -> new int[]{l, b, d, W};
                    case FAIRY -> new int[]{l, mix(l, g2[3], 0.6), W, b};
                    case CRYSTAL, MECH, SKELETON -> new int[]{l, b, m, W};
                    case NEON -> new int[]{b, l, b, W};
                    case LEAF -> new int[]{l, b, m, l};
                    case GALAXY -> new int[]{d, m, b, l};
                    case PEACOCK -> new int[]{m, b, d, g2[2]};
                    default -> new int[]{l, b, m, d};
                };
            }
            case AURA -> {
                return switch (st) {
                    case RUNES -> new int[]{l, b, mix(l, W, 0.5), m};
                    case FIRE_RING -> new int[]{l, b, m, d};
                    case FROST, LIGHTNING, STARS -> new int[]{W, l, b, W};
                    case SMOKE -> new int[]{0, mix(d, m, 0.5), b, 0};
                    case VORTEX, HEXES -> new int[]{b, m, l, 0};
                    case GALAXY_DISC -> new int[]{b, l, W, d};
                    case GEARS -> new int[]{b, m, d, l};
                    case COMPASS -> new int[]{l, b, m, g2[2]};
                    case BUBBLES -> new int[]{l, b, d, W};
                    case LEAVES_RING -> new int[]{l, b, m, l};
                    default -> new int[]{l, b, m, W};
                };
            }
            case HAT -> {
                return switch (st) {
                    case H_NEONRING -> new int[]{b, l, b, W};
                    case H_THORN -> new int[]{m, d, shade(d, 0.5), b};
                    case H_CROWN -> new int[]{l, b, m, g2[2]};
                    case H_ICE -> new int[]{W, l, b, W};
                    case H_FLOWERS -> new int[]{b, l, 0x4AA040, W};
                    case H_CAT -> new int[]{m, d, l, W};
                    case H_FOX -> new int[]{b, m, l, d};
                    case H_BUNNY -> new int[]{l, mix(l, b, 0.3), b, W};
                    case H_HORNS -> new int[]{b, m, d, l};
                    default -> new int[]{l, b, m, l};
                };
            }
            case ORBIT -> {
                return switch (st) {
                    case O_HEART -> new int[]{b, m, W, l};
                    case O_FLAKE, O_NOTE -> new int[]{W, l, b, W};
                    case O_BUTTERFLY -> new int[]{l, b, d, W};
                    case O_BUBBLE -> new int[]{l, b, W, g2[2]};
                    case O_PLANET -> new int[]{l, b, g2[3], W};
                    case O_EYE -> new int[]{0xF4F4F0, b, d, W};
                    case O_STAR -> new int[]{l, b, W, l};
                    default -> new int[]{l, b, m, W};
                };
            }
            case BALLOON -> {
                return switch (st) {
                    case B_STRIPES -> new int[]{b, l, m, g2[2]};
                    case B_GALAXY -> new int[]{m, b, d, l};
                    default -> new int[]{l, b, m, W};
                };
            }
            case OVERHEAD -> {
                return switch (st) {
                    case OH_RAIN -> new int[]{mix(l, W, 0.5), mix(m, l, 0.5), b, m};
                    case OH_SNOW -> new int[]{W, l, W, m};
                    case OH_STORM -> new int[]{mix(m, l, 0.3), d, b, d};
                    case OH_HEART -> new int[]{mix(l, W, 0.5), l, b, m};
                    case OH_THOUGHT -> new int[]{W, l, b, W};
                    default -> new int[]{l, b, m, W};
                };
            }
            case BACK -> {
                return switch (st) {
                    case K_SHIELD, K_ROUNDSHIELD, K_GUITAR, K_BACKPACK -> new int[]{b, m, d == 0 ? 0x2A1A10 : shade(d, 1.6), g2[2]};
                    case K_BOW -> new int[]{l, b, m, W};
                    case K_STAFF -> new int[]{0x8A5A2A, 0x5A3A1A, b, l};
                    default -> new int[]{l, b, shade(m, 0.8), g2[2]};
                };
            }
            case PET -> {
                return switch (st) {
                    case PET_PENGUIN -> new int[]{m, d, l, 0x0A0A0A};
                    case PET_GHOST, PET_CLOUD -> new int[]{mix(l, W, 0.5), l, b, d};
                    case PET_BEE -> new int[]{b, d, mix(l, W, 0.6), 0x1A1A1A};
                    default -> new int[]{b, m, l, mix(d, 0x000000, 0.4)};
                };
            }
            default -> {
                return switch (st) {
                    case P_PAW, P_BOOT -> new int[]{m, b, m, m};
                    case P_MELON -> new int[]{b, m, l, d};
                    case P_HEART, P_STAR -> new int[]{l, b, W, l};
                    default -> new int[]{l, b, m, W};
                };
            }
        }
    }

    // ------------------------------------------------------------------ images

    public static int width(Design d) {
        if (d.kind == Kind.HAT && d.mount == BAND) return 512;
        if (d.kind == Kind.HAT) return 256;
        return d.kind.w;
    }

    public static int height(Design d) {
        if (d.kind == Kind.HAT && d.mount == BAND) return 128;
        if (d.kind == Kind.HAT) return 256;
        return d.kind.h;
    }

    /** The picture of a cosmetic, ARGB with transparency, at full size. */
    public static int[] image(Design d) {
        return image(d, width(d), height(d));
    }

    public static int[] image(Design d, int w, int h) {
        int[] out = new int[w * h];
        double px = 1.0 / Math.max(w, h);
        Painter pt = painter(d);
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++) out[y * w + x] = pt.at((x + 0.5) / w, (y + 0.5) / h, px);
        int glow = glowColor(d);
        if (glow != 0) addGlow(out, w, h, glow, Math.max(2, w / 48), glowStrength(d));
        return out;
    }

    interface Painter {
        int at(double u, double v, double px);
    }

    private static Painter painter(Design d) {
        return switch (d.kind) {
            case WINGS -> wings(d);
            case AURA -> (u, v, px) -> aura(d, u, v, px);
            case ORBIT -> (u, v, px) -> orbit(d, u, v, px);
            case BALLOON -> (u, v, px) -> balloon(d, u, v, px);
            case HAT -> (u, v, px) -> hat(d, u, v, px);
            case PET -> (u, v, px) -> pet(d, u, v, px);
            case BACK -> (u, v, px) -> back(d, u, v, px);
            case OVERHEAD -> (u, v, px) -> overhead(d, u, v, px);
            default -> (u, v, px) -> print(d, u, v, px);
        };
    }

    private static int glowColor(Design d) {
        int[] p = d.pal;
        return switch (d.kind) {
            case WINGS -> switch (d.style) {
                case FLAME -> p[1];
                case NEON -> p[0];
                case GALAXY -> p[2];
                case CRYSTAL -> p[1];
                case FAIRY -> p[3];
                default -> d.name.equals("Archangel") ? p[3] : d.name.equals("Ender Dragon") ? p[3] : 0;
            };
            case AURA -> d.style == SMOKE ? 0x4A3A5A : d.style == RAINBOW ? 0xFFFFFF : p[1];
            case ORBIT -> p[1];
            case HAT -> d.mount == HALO && d.style != H_THORN ? p[1] : 0;
            case PRINT -> d.style == P_FLAME || d.style == P_STAR ? p[1] : 0;
            case OVERHEAD -> d.style == OH_SUN || d.style == OH_MOON ? p[1] : 0;
            case BACK -> d.style == K_STAFF || d.style == K_JETPACK ? p[3] : 0;
            case PET -> d.style == PET_STAR || d.style == PET_JELLY || d.style == PET_GHOST ? p[2] : 0;
            default -> 0;
        };
    }

    private static double glowStrength(Design d) {
        return switch (d.kind) {
            case AURA -> 0.9;
            case ORBIT -> 0.8;
            case WINGS -> d.style == NEON ? 1.0 : 0.6;
            default -> 0.7;
        };
    }

    /** A soft glow of the given color behind the shapes (blurred alpha). */
    static void addGlow(int[] img, int w, int h, int color, int radius, double strength) {
        float[] a = new float[w * h], t = new float[w * h];
        for (int i = 0; i < a.length; i++) a[i] = ((img[i] >>> 24) & 255) / 255f;
        for (int pass = 0; pass < 3; pass++) {
            for (int y = 0; y < h; y++) { // horizontal box blur
                float s = 0;
                int row = y * w;
                for (int x = -radius; x <= radius; x++) s += a[row + Math.max(0, Math.min(w - 1, x))];
                for (int x = 0; x < w; x++) {
                    t[row + x] = s / (2 * radius + 1);
                    s += a[row + Math.min(w - 1, x + radius + 1)] - a[row + Math.max(0, x - radius)];
                }
            }
            for (int x = 0; x < w; x++) { // vertical
                float s = 0;
                for (int y = -radius; y <= radius; y++) s += t[Math.max(0, Math.min(h - 1, y)) * w + x];
                for (int y = 0; y < h; y++) {
                    a[y * w + x] = s / (2 * radius + 1);
                    s += t[Math.min(h - 1, y + radius + 1) * w + x] - t[Math.max(0, y - radius) * w + x];
                }
            }
        }
        for (int i = 0; i < img.length; i++) {
            double ga = Math.min(1, a[i] * 1.6 * strength);
            int c = img[i];
            double ca = ((c >>> 24) & 255) / 255.0;
            if (ga <= 0.003) continue;
            // the shape over the glow
            double outA = ca + ga * (1 - ca);
            int rgb = outA <= 0 ? 0 : mix(color, c & 0xFFFFFF, ca / outA);
            img[i] = ((int) Math.round(outA * 255) << 24) | rgb;
        }
    }

    private static int argb(double alpha, int rgb) {
        int a = (int) Math.round(Math.max(0, Math.min(1, alpha)) * 255);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    /** src over dst (both ARGB). */
    private static int over(int dst, int src) {
        double sa = ((src >>> 24) & 255) / 255.0, da = ((dst >>> 24) & 255) / 255.0;
        double oa = sa + da * (1 - sa);
        if (oa <= 0) return 0;
        int rgb = mix(dst & 0xFFFFFF, src & 0xFFFFFF, sa / oa);
        return argb(oa, rgb);
    }

    // ------------------------------------------------------------------ wings
    // u from the root at the back (0) to the tip (1), v from the top (0) to the bottom (1)

    /** One feather: base point, direction, length, width and row. */
    private record Feather(double x, double y, double dx, double dy, double len, double wid, int row, double seed) {}

    private static double[] arm(double s) {
        double x = 0.04 + 0.62 * s;
        double y = 0.3 - 0.22 * Math.sin(Math.min(1, s / 0.55) * Math.PI / 2) + (s > 0.55 ? (s - 0.55) * 0.06 : 0);
        return new double[]{x, y};
    }

    private static Feather[] feathers(Design d) {
        java.util.List<Feather> list = new java.util.ArrayList<>();
        boolean leafy = d.style == LEAF, mech = d.style == MECH, crystal = d.style == CRYSTAL;
        int n0 = leafy ? 18 : mech ? 14 : crystal ? 15 : 24;
        for (int k = 0; k < n0; k++) { // primaries and secondaries
            double s = k / (double) (n0 - 1);
            double[] p = arm(s);
            double jitter = hash(k, 7, d.name.hashCode()) - 0.5;
            double ang = Math.toRadians(96 - 40 * Math.pow(s, 1.4) + jitter * 3);
            double len = (0.58 + 0.1 * Math.sin(Math.PI * s) - 0.04 * s) * (1 + jitter * 0.06) + (d.style == PEACOCK ? 0.06 : 0);
            double wid = (0.036 + 0.012 * s) * (mech ? 1.2 : crystal ? 1.5 : leafy ? 1.7 : 1);
            list.add(new Feather(p[0], p[1], Math.cos(ang), Math.sin(ang), len, wid, 0, hash(k, 0, d.name.hashCode())));
        }
        if (!leafy && !crystal) {
            int n1 = mech ? 10 : 17;
            for (int k = 0; k < n1; k++) { // coverts
                double s = k / (double) (n1 - 1) * 0.9;
                double[] p = arm(s);
                double ang = Math.toRadians(98 - 40 * Math.pow(s, 1.4));
                double len = (0.58 + 0.1 * Math.sin(Math.PI * s)) * 0.5;
                list.add(new Feather(p[0], p[1], Math.cos(ang), Math.sin(ang), len, 0.05, 1, hash(k, 1, d.name.hashCode())));
            }
            int n2 = mech ? 7 : 13;
            for (int k = 0; k < n2; k++) { // small coverts along the arm
                double s = k / (double) (n2 - 1) * 0.85;
                double[] p = arm(s);
                double ang = Math.toRadians(100 - 40 * s);
                list.add(new Feather(p[0] - 0.01, p[1] - 0.015, Math.cos(ang), Math.sin(ang), 0.17, 0.04, 2, hash(k, 2, d.name.hashCode())));
            }
        }
        return list.toArray(new Feather[0]);
    }

    private static Painter wings(Design d) {
        return switch (d.style) {
            case MEMBRANE, SKELETON -> (u, v, px) -> membrane(d, u, v, px);
            case BUTTERFLY, MORPHO, MOTH -> (u, v, px) -> butterfly(d, u, v, px);
            case FAIRY -> (u, v, px) -> fairy(d, u, v, px);
            default -> {
                Feather[] fs = feathers(d);
                yield (u, v, px) -> feathered(d, fs, u, v, px);
            }
        };
    }

    private static int feathered(Design d, Feather[] fs, double u, double v, double px) {
        int[] p = d.pal;
        // rows drawn back to front: primaries (0), coverts (1), small coverts (2); later rows cover earlier ones
        int result = 0;
        for (int row = 2; row >= 0; row--) {
            for (int i = fs.length - 1; i >= 0; i--) {
                Feather f = fs[i];
                if (f.row != row) continue;
                double rx = u - f.x, ry = v - f.y;
                double a = rx * f.dx + ry * f.dy, bb = -rx * f.dy + ry * f.dx;
                if (a < -0.01 || a > f.len + 0.01) continue;
                double t = Math.max(0, Math.min(1, a / f.len));
                double half = switch (d.style) {
                    case CRYSTAL -> f.wid * (t < 0.7 ? t / 0.7 : (1 - t) / 0.3);
                    case MECH -> f.wid * (t < 0.85 ? 1 : (1 - t) / 0.15);
                    case LEAF -> f.wid * Math.pow(Math.sin(Math.PI * t), 0.9);
                    default -> f.wid * Math.pow(Math.sin(Math.PI * Math.min(1, t * 0.92 + 0.08)), 0.5);
                };
                if (d.style == FLAME) half *= 1 + 0.35 * (fbm(u * 10, v * 10, d.name.hashCode(), 3) - 0.5);
                double ab = Math.abs(bb);
                if (ab > half + px) continue;
                double edge = smooth(half + px, half - px, ab);
                if (edge <= 0) continue;
                int c = featherColor(d, f, t, bb, half, u, v);
                double alpha = edge;
                if (d.style == NEON) {
                    double line = Math.max(smooth(px * 5, px * 1.5, Math.abs(ab - half + px * 3)), smooth(px * 3, px, ab) * (t < 0.95 ? 1 : 0));
                    alpha = edge * Math.max(line, 0.12);
                    c = mix(p[0], p[3], line * 0.4);
                }
                int col = argb(alpha, c);
                result = result == 0 ? col : over(col, result);
                if (alpha >= 0.99) return result;
            }
        }
        return result;
    }

    private static int featherColor(Design d, Feather f, double t, double b, double half, double u, double v) {
        int[] p = d.pal;
        double across = half <= 0 ? 0 : b / half; // -1..1
        int c;
        switch (d.style) {
            case FLAME -> c = grad(t * 0.85 + (1 - f.row * 0.3) * 0.15, p[0], p[1], p[2], p[3]);
            case GALAXY -> {
                double n = fbm(u * 4 + 1.5 * fbm(u * 2, v * 2, 7, 4), v * 4, 11, 5);
                c = grad(n, p[0], p[1], p[2]);
                c = screen(c, p[3], smooth(0.6, 0.85, fbm(u * 6, v * 6, 3, 4)) * 0.7);
                if (hash((long) (u * 300), (long) (v * 300), 5) < 0.004) c = 0xFFFFFF;
                return shade(c, 1 - Math.abs(across) * 0.25);
            }
            case CRYSTAL -> {
                c = grad(t, p[0], p[1], p[2]);
                c = shade(c, across > 0 ? 1.15 : 0.8);
                if (Math.abs(across) < 0.05) c = mix(c, p[3], 0.6);
                return c;
            }
            case MECH -> {
                c = grad(0.5 + 0.5 * Math.sin(across * 2.4 + t * 1.5), p[2], p[1], p[0]);
                if (Math.abs(across) > 0.86) c = shade(p[2], 0.9);
                double rv = Math.hypot((t - 0.1) * f.len, b);
                if (rv < 0.012) c = mix(p[0], p[3], 0.5);
                return c;
            }
            case LEAF -> {
                c = mix(p[1], p[0], f.seed * 0.6 + t * 0.4);
                c = mix(c, p[2], f.seed > 0.7 ? 0.35 : 0);
                double side = Math.abs(Math.sin((t * f.len - Math.abs(b) * 0.9) * 120));
                if (Math.abs(across) < 0.07) c = mix(c, p[3], 0.6);
                else if (side < 0.12) c = mix(c, p[3], 0.25);
                return shade(c, 0.85 + 0.2 * (1 - Math.abs(across)));
            }
            case OWL -> {
                c = grad(t, p[0], p[1], p[2]);
                if (Math.sin(t * f.len * 90 + across) > 0.55) c = shade(p[3], 1.1);
                if (f.row == 0 && t > 0.85) c = shade(p[3], 0.9);
            }
            case PEACOCK -> {
                c = grad(t, p[0], p[1]);
                if (f.row == 0) { // the eye at the tip
                    double ex = (t - 0.82) * f.len / 0.05, ey = across * 1.0;
                    double e = Math.hypot(ex, ey);
                    if (e < 1) c = e < 0.35 ? p[2] : e < 0.6 ? mix(p[1], p[2], 0.3) : p[3];
                }
            }
            default -> {
                c = f.row == 0 ? grad(t, p[0], p[1], p[2]) : f.row == 1 ? grad(t, p[0], p[1]) : p[0];
                if (d.name.equals("Archangel") && f.row == 0 && t > 0.75) c = mix(c, p[2], (t - 0.75) * 3);
                if (d.name.equals("Melon") && f.row == 0 && t > 0.8) c = mix(c, p[2], (t - 0.8) * 4);
                if (d.name.equals("Raven")) c = mix(c, p[3], Math.max(0, across) * 0.35);
            }
        }
        c = shade(c, 0.94 + 0.12 * f.seed);
        // the shaft and the barbs of a feather
        if (Math.abs(across) < 0.07 && t < 0.97) c = mix(c, d.style == FLAME ? p[0] : shade(c, 0.82), 0.6);
        double barbs = Math.sin((t * f.len * 1.0 - Math.abs(b) * 0.55) * 260);
        c = shade(c, 0.93 + 0.07 * barbs);
        c = shade(c, 1 - 0.3 * across * across * across * across);
        // a little shadow where the row above overlaps
        if (f.row == 0 && t < 0.25) c = shade(c, 0.85 + 0.6 * t);
        return c;
    }

    private static int membrane(Design d, double u, double v, double px) {
        int[] p = d.pal;
        boolean bones = d.style == SKELETON, demon = d.name.equals("Demon");
        double wx = 0.34, wy = 0.13; // the wrist
        double[][] tips = {{0.98, 0.16}, {0.95, 0.5}, {0.78, 0.78}, {0.52, 0.92}, {0.18, 0.84}};
        double rx = u - wx, ry = v - wy;
        double rho = Math.hypot(rx, ry), th = Math.atan2(ry, rx);
        int result = 0;
        // membrane between the fingers (scalloped edges), and between the last finger and the body
        if (!bones) {
            double inside = -1;
            for (int i = 0; i < tips.length - 1; i++) {
                double t0 = Math.atan2(tips[i][1] - wy, tips[i][0] - wx), t1 = Math.atan2(tips[i + 1][1] - wy, tips[i + 1][0] - wx);
                if (th >= t0 && th <= t1) {
                    double f = (th - t0) / (t1 - t0);
                    double r0 = Math.hypot(tips[i][0] - wx, tips[i][1] - wy), r1 = Math.hypot(tips[i + 1][0] - wx, tips[i + 1][1] - wy);
                    double R = r0 + (r1 - r0) * f - 0.14 * Math.sin(Math.PI * f) * (0.6 + 0.4 * (r0 + r1) / 2);
                    inside = R - rho;
                }
            }
            // the part from the arm to the body: between the arm, the body edge and the last finger
            double tl = Math.atan2(tips[4][1] - wy, tips[4][0] - wx);
            if (u < wx && th > tl - 0.01 || (u < wx && v > wy && th > Math.PI / 2)) {
                double armY = 0.2 + (wy - 0.2) * (u / wx);
                double lastX = wx + (tips[4][0] - wx) * ((v - wy) / (tips[4][1] - wy));
                if (v > armY && v < tips[4][1] + 0.0 && (u > 0.0)) {
                    double scal = 0.05 * Math.sin(Math.PI * Math.min(1, Math.max(0, (v - armY) / (tips[4][1] - armY))));
                    if (u < lastX + scal || th > tl) inside = Math.max(inside, Math.min(v - armY, 0.06));
                }
            }
            if (u <= 0.005) inside = -1;
            if (inside > -px) {
                double a = smooth(-px, px, inside);
                double shadeR = rho / 0.85;
                int c = grad(shadeR, p[0], p[1]);
                // veins
                double vein = Math.abs(Math.sin(th * 40 + fbm(u * 6, v * 6, 5, 2) * 3));
                c = shade(c, 0.88 + 0.12 * vein);
                c = shade(c, 0.9 + 0.2 * fbm(u * 20, v * 20, d.name.hashCode(), 3));
                double alpha = a * (demon ? 0.95 : 0.9);
                result = argb(alpha, c);
            }
        }
        // bones: the arm and the fingers
        double bw = bones ? 0.022 : 0.016;
        double best = bone(u, v, 0.0, 0.2, wx, wy, bw * 1.3);
        for (double[] t : tips) best = Math.max(best, bone(u, v, wx, wy, t[0], t[1], bw * (bones ? 1 : 0.8)));
        if (bones) { // ribs between the fingers like a skeleton fan
            for (int i = 0; i < tips.length; i++) {
                double mx = wx + (tips[i][0] - wx) * 0.55, my = wy + (tips[i][1] - wy) * 0.55;
                best = Math.max(best, bone(u, v, mx, my, mx + (tips[i][0] - wx) * 0.25 - 0.06, my + 0.12, bw * 0.6));
            }
        }
        if (best > 0) {
            int c = bones ? grad(0.5 + 0.5 * Math.sin(u * 30), p[0], p[1]) : p[2];
            c = shade(c, 0.8 + 0.4 * best);
            result = over(result, argb(smooth(0, 0.3, best), c));
        }
        // the claw at the wrist and the tips
        double claw = Math.hypot(u - wx, v - wy + 0.025);
        if (claw < 0.03) result = over(result, argb(smooth(0.03, 0.025, claw), p[3]));
        if (demon || d.name.equals("Ender Dragon")) for (double[] t : tips) {
            double dd = Math.hypot(u - t[0], v - t[1]);
            if (dd < 0.02) result = over(result, argb(smooth(0.02, 0.015, dd), p[3]));
        }
        return result;
    }

    /** How deep a point is inside a round bone from (x0, y0) to (x1, y1), 0 outside, 1 on the middle line. */
    private static double bone(double u, double v, double x0, double y0, double x1, double y1, double w) {
        double ex = x1 - x0, ey = y1 - y0;
        double t = Math.max(0, Math.min(1, ((u - x0) * ex + (v - y0) * ey) / (ex * ex + ey * ey)));
        double taper = w * (1 - 0.5 * t);
        double dd = Math.hypot(u - x0 - ex * t, v - y0 - ey * t);
        return Math.max(0, 1 - dd / taper);
    }

    private static double ellipse(double u, double v, double cx, double cy, double rx, double ry, double rot) {
        double c = Math.cos(rot), s = Math.sin(rot);
        double x = (u - cx) * c + (v - cy) * s, y = -(u - cx) * s + (v - cy) * c;
        return Math.hypot(x / rx, y / ry);
    }

    private static int butterfly(Design d, double u, double v, double px) {
        int[] p = d.pal;
        boolean moth = d.style == MOTH, morpho = d.style == MORPHO;
        double e1 = ellipse(u, v, 0.48, 0.28, 0.47, 0.25, Math.toRadians(-22));
        double e2 = ellipse(u, v, 0.32, 0.62, 0.3, 0.24, Math.toRadians(25));
        double tail = 2;
        if (moth) { // the long tail of the luna moth
            double tx = 0.38 + (v - 0.75) * 0.45;
            if (v > 0.7 && v < 0.98) tail = Math.abs(u - tx) / (0.05 * (1 - (v - 0.7) / 0.3) + 0.012);
        }
        double root = Math.hypot(u - 0.0, (v - 0.45) * 1.4);
        double e = Math.min(Math.min(e1, e2), Math.min(tail, root / 0.08));
        if (e > 1 + px * 4) return 0;
        double alpha = smooth(1 + px * 3, 1 - px * 3, e);
        double eb = Math.min(e1, e2);
        double ang = Math.atan2(v - 0.45, u);
        int c;
        if (morpho) {
            c = grad(Math.min(1, eb), p[0], p[1], p[2]);
            c = screen(c, p[0], Math.max(0, Math.sin(ang * 3 + u * 4)) * 0.25 * (1 - eb));
            if (eb > 0.82) c = p[2];
            if (eb > 0.86 && eb < 0.95 && hash((long) (Math.atan2(v - 0.45, u - 0.2) * 30), 1, 3) < 0.5 && Math.abs(Math.sin(Math.atan2(v - 0.45, u - 0.2) * 30)) > 0.6) c = p[3];
        } else if (moth) {
            c = grad(Math.min(1, eb * 0.9), p[0], p[1]);
            if (e1 > 0.0 && ellipse(u, v, 0.5, 0.24, 0.47, 0.25, Math.toRadians(-22)) > 0.93 && e1 < 1) c = p[3];
            double spot = Math.hypot(u - 0.36, v - 0.55);
            if (spot < 0.06) c = spot < 0.025 ? p[3] : spot < 0.04 ? p[2] : mix(p[2], p[0], 0.4);
            if (tail < 1) c = grad((v - 0.7) / 0.3, p[1], p[2]);
        } else { // monarch: orange cells between black veins, black border with white dots
            c = grad(Math.min(1, eb), p[0], p[1]);
            double vein = Math.abs(Math.sin(ang * 9 + Math.sin(u * 5) * 0.6));
            if (vein < 0.12) c = p[2];
            if (eb > 0.8) {
                c = p[2];
                double ringAng = Math.atan2(v - 0.45, u - 0.15);
                double dot = Math.abs(Math.sin(ringAng * 22));
                if (eb > 0.86 && eb < 0.94 && dot > 0.85) c = p[3];
            }
            if (u < 0.06) c = p[2];
        }
        return argb(alpha, c);
    }

    private static int fairy(Design d, double u, double v, double px) {
        int[] p = d.pal;
        double e1 = ellipse(u, v, 0.5, 0.26, 0.5, 0.16, Math.toRadians(-18));
        double e2 = ellipse(u, v, 0.36, 0.6, 0.34, 0.12, Math.toRadians(28));
        double e = Math.min(e1, e2);
        if (e > 1 + px * 4) return 0;
        double alpha = smooth(1 + px * 3, 1 - px * 3, e);
        double hue = (Math.atan2(v - 0.45, u) * 0.4 + u * 0.8) % 1;
        int c = grad(0.5 + 0.5 * Math.sin(hue * 6.28), p[0], p[1], p[3]);
        double vein = Math.abs(Math.sin(Math.atan2(v - 0.45, u) * 16));
        double edge = smooth(0.8, 1.0, e);
        double a = 0.35 + 0.5 * edge + (vein < 0.08 ? 0.4 : 0);
        c = mix(c, p[2], edge * 0.6 + (vein < 0.08 ? 0.5 : 0));
        double sp = hash((long) (u * 90), (long) (v * 90), 9);
        if (sp < 0.02) {
            double cx = (Math.floor(u * 90) + 0.5) / 90, cy = (Math.floor(v * 90) + 0.5) / 90;
            double dd = Math.hypot(u - cx, v - cy) * 90;
            c = mix(c, 0xFFFFFF, Math.max(0, 1 - dd * 2));
            a = Math.max(a, 1 - dd * 2);
        }
        return argb(alpha * Math.min(1, a), c);
    }

    // ------------------------------------------------------------------ auras (seen from above, centred)

    private static int aura(Design d, double u, double v, double px) {
        int[] p = d.pal;
        double x = (u - 0.5) * 2, y = (v - 0.5) * 2;
        double r = Math.hypot(x, y), th = Math.atan2(y, x);
        px *= 2;
        long seed = d.name.hashCode();
        if (r > 1) return 0;
        double fade = smooth(1.0, 0.92, r);
        return switch (d.style) {
            case RUNES -> {
                double a = 0;
                a = Math.max(a, ring(r, 0.93, 0.012, px));
                a = Math.max(a, ring(r, 0.86, 0.006, px));
                a = Math.max(a, ring(r, 0.62, 0.008, px));
                a = Math.max(a, ring(r, 0.56, 0.004, px));
                // rune marks between the outer rings
                if (r > 0.87 && r < 0.92) {
                    double k = th / (Math.PI * 2) * 36;
                    double f = k - Math.floor(k);
                    int glyph = (int) Math.floor(k) & 7;
                    double lx = f - 0.5, ly = (r - 0.895) / 0.025;
                    boolean on = switch (glyph) {
                        case 0 -> Math.abs(lx) < 0.08;
                        case 1 -> Math.abs(lx - ly * 0.4) < 0.08 || Math.abs(ly) < 0.15 && Math.abs(lx) < 0.3;
                        case 2 -> Math.abs(Math.abs(lx) - 0.25) < 0.07 || Math.abs(ly) < 0.12;
                        case 3 -> Math.abs(Math.hypot(lx, ly * 0.5) - 0.28) < 0.07;
                        case 4 -> Math.abs(lx + ly * 0.4) < 0.08 || Math.abs(ly - 0.6) < 0.15 && Math.abs(lx) < 0.3;
                        case 5 -> Math.abs(lx) < 0.07 || Math.abs(ly + 0.5) < 0.15 && Math.abs(lx) < 0.3;
                        case 6 -> Math.abs(Math.abs(lx) - ly * 0.35 - 0.1) < 0.07;
                        default -> Math.abs(lx - 0.2) < 0.07 || Math.abs(ly) < 0.12 && lx > -0.3;
                    };
                    if (on) a = Math.max(a, 0.95);
                }
                // a seven pointed star of lines
                for (int i = 0; i < 7; i++) {
                    double a0 = i * Math.PI * 2 / 7, a1 = (i + 3) * Math.PI * 2 / 7;
                    a = Math.max(a, line(x, y, Math.cos(a0) * 0.62, Math.sin(a0) * 0.62, Math.cos(a1) * 0.62, Math.sin(a1) * 0.62, 0.007, px));
                }
                a = Math.max(a, ring(r, 0.2, 0.006, px));
                for (int i = 0; i < 7; i++) {
                    double a0 = i * Math.PI * 2 / 7;
                    double cx = Math.cos(a0) * 0.62, cy = Math.sin(a0) * 0.62;
                    a = Math.max(a, ring(Math.hypot(x - cx, y - cy), 0.05, 0.006, px));
                }
                int c = mix(p[1], p[0], a);
                yield argb(a * fade, mix(c, p[2], smooth(0.9, 1, a) * 0.4));
            }
            case FIRE_RING -> {
                double n = fbm(th * 3 + 10, r * 6 - 2, seed, 5);
                double band = 1 - Math.abs(r - 0.72) / (0.18 + 0.12 * n);
                double heat = Math.max(0, band) * (0.6 + 0.6 * n);
                if (heat <= 0.02) yield 0;
                int c = grad(1 - Math.min(1, heat), p[0], p[1], p[2], p[3]);
                yield argb(Math.min(1, heat * 1.6) * fade, c);
            }
            case FROST -> {
                double a = ring(r, 0.9, 0.01, px);
                double sym = Math.abs(((th / (Math.PI / 3)) % 1 + 1) % 1 - 0.5) * Math.PI / 3; // fold into one twelfth
                double fx = Math.cos(sym) * r, fy = Math.sin(sym) * r;
                a = Math.max(a, line(fx, fy, 0.05, 0, 0.85, 0, 0.012, px));
                for (int i = 1; i <= 4; i++) {
                    double bx = 0.18 * i;
                    double len = 0.16 * (1.1 - i * 0.18);
                    a = Math.max(a, line(fx, fy, bx, 0, bx + len * 0.7, len * 0.7, 0.008, px));
                }
                a = Math.max(a, ring(r, 0.32, 0.006, px) * 0.8);
                double frost = smooth(0.55, 0.75, fbm(x * 8, y * 8, seed, 4)) * smooth(0.98, 0.7, r) * 0.25;
                a = Math.max(a, frost);
                yield argb(a * fade, mix(p[2], p[0], a));
            }
            case PETALS -> {
                double a = 0;
                int c = p[1];
                for (int i = 0; i < 14; i++) {
                    double ang = i * Math.PI * 2 / 14 + hash(i, 1, seed) * 0.3, rad = 0.6 + 0.25 * hash(i, 2, seed);
                    double cx = Math.cos(ang) * rad, cy = Math.sin(ang) * rad;
                    double rot = ang + hash(i, 3, seed) * 3;
                    double lx = (x - cx) * Math.cos(rot) + (y - cy) * Math.sin(rot), ly = -(x - cx) * Math.sin(rot) + (y - cy) * Math.cos(rot);
                    double e = Math.hypot(lx / 0.14, ly / 0.085);
                    double notch = lx > 0.1 && Math.abs(ly) < 0.02 ? 1 : 0;
                    if (e < 1 && notch == 0) {
                        double pa = smooth(1, 0.85, e);
                        if (pa > a) {
                            a = pa;
                            c = mix(p[0], p[2], e * 0.8);
                        }
                    }
                }
                a = Math.max(a, ring(r, 0.75, 0.004, px) * 0.6);
                yield argb(a * fade, c);
            }
            case GALAXY_DISC -> {
                double arms = Math.sin(th * 2 - Math.log(r + 0.05) * 4);
                double n = fbm(x * 3, y * 3, seed, 5);
                double dens = smooth(-0.2, 1, arms) * smooth(1, 0.2, r) * (0.5 + n * 0.7) + smooth(0.25, 0, r) * 1.2;
                int c = grad(Math.min(1, r * 1.2), p[2], p[0], p[1], p[3]);
                double a = Math.min(1, dens) * 0.85;
                if (hash((long) (x * 120), (long) (y * 120), seed) < 0.01 && r < 0.95) {
                    a = Math.max(a, 0.9);
                    c = 0xFFFFFF;
                }
                yield argb(a * fade, c);
            }
            case VORTEX -> {
                double sw = th + r * 6;
                double arms = 0.5 + 0.5 * Math.sin(sw * 4 + fbm(x * 4, y * 4, seed, 3) * 2);
                double a = arms * smooth(1, 0.5, r) * smooth(0.0, 0.25, r) * 0.9;
                a = Math.max(a, smooth(0.18, 0.1, r)) * fade;
                int c = mix(p[1], p[0], arms);
                if (r < 0.18) c = mix(p[3], p[2], smooth(0.08, 0.18, r));
                yield argb(a, c);
            }
            case LIGHTNING -> {
                double a = ring(r, 0.85, 0.008, px) * 0.6;
                for (int i = 0; i < 6; i++) {
                    double a0 = i * Math.PI * 2 / 6 + hash(i, 0, seed);
                    // a jagged bolt along the ring
                    double rel = ((th - a0) % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
                    if (rel < 1.0) {
                        double jag = 0.85 + 0.06 * (fbm(rel * 8, i, seed, 3) - 0.5) * 4;
                        a = Math.max(a, smooth(0.02, 0.004, Math.abs(r - jag)));
                        double fork = 0.85 + 0.12 * (fbm(rel * 12, i + 9, seed, 3) - 0.5) * 4;
                        if (rel > 0.3 && rel < 0.7) a = Math.max(a, smooth(0.012, 0.003, Math.abs(r - fork)) * 0.8);
                    }
                }
                yield argb(a * fade, mix(p[2], p[0], a));
            }
            case HEXES -> {
                double s = 9;
                double hx = x * s, hy = y * s;
                double best = 0;
                double row = Math.round(hy / 1.5);
                for (double rr = row - 1; rr <= row + 1; rr++) {
                    double off = (Math.floorMod((long) rr, 2) == 1) ? Math.sqrt(3) / 2 : 0;
                    double col = Math.round((hx - off) / Math.sqrt(3));
                    for (double cc = col - 1; cc <= col + 1; cc++) {
                        double cx = cc * Math.sqrt(3) + off, cy = rr * 1.5;
                        double dx = Math.abs(hx - cx), dy = Math.abs(hy - cy);
                        double e = Math.max(dx * 0.5 + dy * 0.866, dx) ; // pointy hexagon "radius"
                        best = Math.max(best, 0.866 - e + 1);
                    }
                }
                double edge = smooth(1.08, 1.0, best);
                double a = edge * smooth(1, 0.3, r) + ring(r, 0.95, 0.01, px);
                yield argb(Math.min(1, a) * fade, mix(p[1], p[0], edge));
            }
            case SUNRAYS -> {
                double ray = Math.pow(0.5 + 0.5 * Math.cos(th * 16), 6) * smooth(1, 0.35, r);
                double ray2 = Math.pow(0.5 + 0.5 * Math.cos(th * 16 + Math.PI), 10) * smooth(0.8, 0.35, r) * 0.6;
                double core = smooth(0.38, 0.3, r) * 0.0 + ring(r, 0.32, 0.02, px);
                double a = Math.max(Math.max(ray, ray2), core);
                yield argb(a * fade, grad(r, p[0], p[1], p[2]));
            }
            case MOONS -> {
                double a = ring(r, 0.78, 0.004, px) * 0.6;
                int c = p[0];
                for (int i = 0; i < 8; i++) {
                    double ang = i * Math.PI * 2 / 8;
                    double cx = Math.cos(ang) * 0.78, cy = Math.sin(ang) * 0.78;
                    double dd = Math.hypot(x - cx, y - cy);
                    if (dd < 0.1) {
                        double phase = (i / 8.0) * 2 - 1;
                        double shadow = Math.hypot(x - cx - phase * 0.12, y - cy);
                        double lit = (i == 0) ? 0.25 : smooth(0.09, 0.11, shadow);
                        if (i == 4) lit = 1;
                        a = Math.max(a, smooth(0.1, 0.09, dd));
                        c = mix(p[2], p[0], lit);
                    }
                }
                yield argb(a * fade, c);
            }
            case GEARS -> {
                double a = 0;
                double[][] gears = {{0, 0, 0.42, 14}, {0.66, 0.2, 0.22, 9}, {-0.5, 0.5, 0.25, 10}, {-0.3, -0.66, 0.24, 9}, {0.45, -0.6, 0.18, 8}};
                int c = p[1];
                for (double[] g : gears) {
                    double gx = x - g[0], gy = y - g[1];
                    double gr = Math.hypot(gx, gy), ga = Math.atan2(gy, gx);
                    double teeth = g[2] + 0.035 * (Math.cos(ga * g[3]) > 0.3 ? 1 : 0);
                    double inGear = smooth(teeth + px, teeth - px, gr) * smooth(g[2] * 0.35 - px, g[2] * 0.35 + px, gr);
                    double spokes = Math.abs(Math.sin(ga * 3)) < 0.2 || gr > g[2] * 0.75 ? 1 : 0;
                    double v2 = inGear * (gr < g[2] * 0.75 ? spokes : 1);
                    if (v2 > a) {
                        a = v2;
                        c = shade(grad(gr / g[2], p[0], p[1], p[2]), 0.85 + 0.3 * Math.sin(ga + 1));
                    }
                }
                yield argb(a * fade * 0.95, c);
            }
            case RIPPLES -> {
                double w = Math.pow(Math.max(0, Math.sin(r * 26)), 8) * smooth(1, 0.15, r);
                yield argb(w * fade, mix(p[2], p[0], w));
            }
            case BUBBLES -> {
                double a = 0;
                int c = p[1];
                for (int i = 0; i < 26; i++) {
                    double ang = hash(i, 0, seed) * Math.PI * 2, rad = 0.35 + 0.55 * hash(i, 1, seed), br = 0.03 + 0.07 * hash(i, 2, seed);
                    double dd = Math.hypot(x - Math.cos(ang) * rad, y - Math.sin(ang) * rad);
                    double rim = smooth(br, br * 0.75, dd) - smooth(br * 0.75, br * 0.6, dd) * 0.7;
                    double hl = smooth(br * 0.3, 0, Math.hypot(x - Math.cos(ang) * rad + br * 0.35, y - Math.sin(ang) * rad + br * 0.35));
                    if (rim + hl > a) {
                        a = Math.min(1, rim + hl);
                        c = mix(p[1], p[3], hl);
                    }
                }
                double goo = smooth(0.15, 0.0, Math.abs(r - 0.7 - 0.05 * Math.sin(th * 7))) * 0.6;
                if (goo > a) {
                    a = goo;
                    c = p[0];
                }
                yield argb(a * fade, c);
            }
            case RAINBOW -> {
                double band = 1 - Math.abs(r - 0.75) / 0.18;
                if (band <= 0) yield 0;
                int c = java.awt.Color.HSBtoRGB((float) ((r - 0.57) / 0.36), 0.75f, 1f) & 0xFFFFFF;
                yield argb(smooth(0, 0.3, band) * fade, c);
            }
            case COINS -> {
                double a = 0;
                int c = p[1];
                for (int i = 0; i < 16; i++) {
                    double ang = i * Math.PI * 2 / 16, rad = 0.78;
                    double cx = Math.cos(ang) * rad, cy = Math.sin(ang) * rad;
                    double dd = Math.hypot(x - cx, y - cy);
                    if (dd < 0.09) {
                        a = smooth(0.09, 0.085, dd);
                        c = dd > 0.07 ? p[2] : grad(0.5 + 0.5 * ((x - cx) - (y - cy)) / 0.09, p[1], p[0]);
                        if (dd < 0.04 && Math.abs(x - cx) < 0.01) c = p[2];
                    }
                }
                a = Math.max(a, ring(r, 0.62, 0.006, px) * 0.6);
                yield argb(a * fade, c);
            }
            case STARS -> {
                double a = 0;
                int c = p[0];
                for (int i = 0; i < 12; i++) {
                    double ang = i * Math.PI * 2 / 12 + hash(i, 0, seed) * 0.3, rad = 0.55 + 0.35 * hash(i, 1, seed);
                    double cx = Math.cos(ang) * rad, cy = Math.sin(ang) * rad, s = 0.05 + 0.05 * hash(i, 2, seed);
                    double e = CapeArt.starSdf(x - cx, y - cy, s, s * 0.42, 5);
                    double sa = smooth(px, -px, e);
                    if (sa > a) {
                        a = sa;
                        c = mix(p[1], p[0], 0.5);
                    }
                }
                a = Math.max(a, ring(r, 0.75, 0.003, px) * 0.5);
                yield argb(a * fade, c);
            }
            case SMOKE -> {
                double n = fbm(x * 3 + Math.cos(th) * 0.5, y * 3, seed, 5);
                double a = smooth(0.3, 0.6, n) * smooth(1, 0.45, r) * smooth(0.1, 0.4, r);
                yield argb(Math.min(1, a * 1.3) * fade, mix(p[1], p[2], smooth(0.4, 0.8, n)));
            }
            case LEAVES_RING -> {
                double a = 0;
                int c = p[1];
                for (int i = 0; i < 18; i++) {
                    double ang = i * Math.PI * 2 / 18;
                    double cx = Math.cos(ang) * 0.75, cy = Math.sin(ang) * 0.75;
                    double rot = ang + Math.PI / 2 + 0.5;
                    double lx = (x - cx) * Math.cos(rot) + (y - cy) * Math.sin(rot), ly = -(x - cx) * Math.sin(rot) + (y - cy) * Math.cos(rot);
                    double half = 0.06 * Math.sin(Math.PI * Math.max(0, Math.min(1, (lx + 0.12) / 0.24)));
                    if (Math.abs(lx) < 0.12 && Math.abs(ly) < half) {
                        a = smooth(half, half - 0.006, Math.abs(ly));
                        c = Math.abs(ly) < 0.006 ? p[3] : mix(p[0], p[1], (lx + 0.12) / 0.24);
                        if (i % 3 == 0) c = mix(c, p[2], 0.3);
                    }
                }
                a = Math.max(a, ring(r, 0.75, 0.006, px) * 0.8);
                yield argb(a * fade, a > 0.79 && a < 0.81 ? p[2] : c);
            }
            case MELON_RING -> {
                double a = 0;
                int c;
                if (r > 0.86 && r < 0.95) {
                    a = smooth(0.95, 0.94, r) * smooth(0.86, 0.87, r);
                    c = Math.sin(th * 30) > 0 ? p[0] : p[1];
                } else if (r > 0.82 && r <= 0.86) {
                    a = 1;
                    c = 0xE8FFD8;
                } else if (r > 0.55 && r <= 0.82) {
                    a = 0.95;
                    c = shade(p[2], 0.9 + 0.2 * fbm(x * 20, y * 20, seed, 3));
                    double k = th / (Math.PI * 2) * 24;
                    double f = k - Math.floor(k) - 0.5;
                    if (Math.abs(r - 0.68) < 0.035 && Math.abs(f) < 0.12 && ((int) Math.floor(k) & 1) == 0) c = p[3];
                } else {
                    c = 0;
                }
                yield argb(a * fade, c);
            }
            case CRYSTAL_RING -> {
                double a = ring(r, 0.55, 0.006, px) * 0.7;
                int c = p[1];
                for (int i = 0; i < 12; i++) {
                    double ang = i * Math.PI * 2 / 12;
                    double lx = x * Math.cos(ang) + y * Math.sin(ang), ly = -x * Math.sin(ang) + y * Math.cos(ang);
                    double len = i % 2 == 0 ? 0.36 : 0.24;
                    double t = (lx - 0.6) / len;
                    if (t > 0 && t < 1) {
                        double half = 0.07 * (t < 0.3 ? t / 0.3 : (1 - t) / 0.7);
                        if (Math.abs(ly) < half) {
                            a = smooth(half, half - px, Math.abs(ly));
                            c = ly > 0 ? p[0] : p[2];
                            if (Math.abs(ly) < 0.006) c = p[3];
                        }
                    }
                }
                yield argb(a * fade, c);
            }
            case MANDALA -> {
                double a = 0;
                int c = p[1];
                double outer = 0.62 + 0.28 * Math.pow(Math.abs(Math.cos(th * 6)), 0.7);
                double petals = smooth(0.012 + px, 0.012 - px, Math.abs(r - outer)) ;
                double inner = 0.3 + 0.16 * Math.pow(Math.abs(Math.cos(th * 4 + 0.4)), 0.7);
                double petals2 = smooth(0.01 + px, 0.01 - px, Math.abs(r - inner));
                double fill = r < outer && r > 0.5 ? 0.18 : 0;
                a = Math.max(Math.max(petals, petals2), fill);
                a = Math.max(a, ring(r, 0.5, 0.005, px));
                a = Math.max(a, ring(r, 0.15, 0.006, px));
                double k = th / (Math.PI * 2) * 24;
                if (Math.abs(r - 0.42) < 0.015 && Math.abs(k - Math.round(k)) < 0.2) a = 1;
                c = mix(p[1], p[0], a);
                yield argb(a * fade, c);
            }
            default -> { // compass rose
                double a = ring(r, 0.9, 0.01, px) + ring(r, 0.84, 0.004, px);
                int c = p[1];
                for (int i = 0; i < 8; i++) {
                    double ang = i * Math.PI / 4;
                    double len = i % 2 == 0 ? 0.8 : 0.5, wid = i % 2 == 0 ? 0.1 : 0.07;
                    double lx = x * Math.cos(ang) + y * Math.sin(ang), ly = -x * Math.sin(ang) + y * Math.cos(ang);
                    if (lx > 0 && lx < len && Math.abs(ly) < wid * (1 - lx / len)) {
                        a = 1;
                        c = ly > 0 ? p[0] : p[2];
                        if (i == 6) c = ly > 0 ? p[3] : shade(p[3], 0.6);
                    }
                }
                double tick = Math.abs(Math.sin(th * 36));
                if (r > 0.84 && r < 0.9 && tick < 0.15) a = 1;
                yield argb(Math.min(1, a) * fade, c);
            }
        };
    }

    private static double ring(double r, double at, double w, double px) {
        return smooth(w + px, w - px, Math.abs(r - at));
    }

    private static double line(double x, double y, double x0, double y0, double x1, double y1, double w, double px) {
        double ex = x1 - x0, ey = y1 - y0;
        double t = Math.max(0, Math.min(1, ((x - x0) * ex + (y - y0) * ey) / (ex * ex + ey * ey)));
        double dd = Math.hypot(x - x0 - ex * t, y - y0 - ey * t);
        return smooth(w + px, w - px, dd);
    }

    // ------------------------------------------------------------------ orbit sprites (centred, -1..1)

    private static int orbit(Design d, double u, double v, double px) {
        int[] p = d.pal;
        double x = (u - 0.5) * 2, y = (v - 0.5) * 2;
        px *= 2;
        double r = Math.hypot(x, y);
        long seed = d.name.hashCode();
        double e; // signed distance of the main shape (inside < 0)
        int c;
        switch (d.style) {
            case O_STAR -> {
                e = CapeArt.starSdf(x, y + 0.04, 0.62, 0.27, 5);
                c = grad(Math.min(1, r / 0.6), p[2], p[0], p[1]);
            }
            case O_HEART -> {
                e = heartSdf(x / 0.75, y / 0.75) * 0.75;
                c = grad(0.5 + 0.5 * (y + x * 0.4), p[0], p[1]);
                if (Math.hypot(x + 0.22, y + 0.2) < 0.1) c = mix(c, p[2], 0.7);
            }
            case O_MELON -> {
                double cx = 0, cy = -0.25;
                double rr = Math.hypot(x - cx, y - cy);
                boolean lower = y > cy;
                e = lower ? rr - 0.62 : 1;
                if (!lower) e = Math.max(cy - y, rr - 0.62);
                c = rr > 0.55 ? p[1] : rr > 0.48 ? 0xE8FFD8 : p[2];
                if (rr < 0.45 && rr > 0.2) {
                    double ang = Math.atan2(y - cy, x - cx);
                    double k = ang / Math.PI * 8;
                    if (Math.abs(k - Math.round(k)) < 0.12 && Math.abs(rr - 0.33) < 0.05) c = p[3];
                }
            }
            case O_SHARD -> {
                e = CapeArt.polySdf(x, y, new double[][]{{0, -0.85}, {0.28, -0.1}, {0.12, 0.8}, {-0.2, 0.3}, {-0.3, -0.3}});
                c = x + y * 0.2 > 0 ? p[0] : p[1];
                if (Math.abs(x - 0.02 - y * 0.15) < 0.03) c = p[3];
            }
            case O_MOON -> {
                double outer = r - 0.62, cut = Math.hypot(x - 0.28, y + 0.12) - 0.52;
                e = Math.max(outer, -cut);
                c = shade(p[0], 0.85 + 0.25 * fbm(x * 6, y * 6, seed, 3));
                if (Math.hypot(x + 0.3, y - 0.2) < 0.08 || Math.hypot(x + 0.15, y + 0.3) < 0.06) c = p[1];
            }
            case O_WISP -> {
                double flick = fbm(x * 3, y * 2, seed, 3);
                double ty = (y + 0.7) / 1.4; // 0 top .. 1 bottom
                double half = 0.42 * Math.pow(Math.max(0, ty), 0.8) * (ty < 0.75 ? 1 : (1 - ty) / 0.25 + 0.0);
                half *= 0.8 + 0.4 * flick;
                e = Math.abs(x + Math.sin(ty * 5) * 0.08) - half;
                if (ty < 0 || ty > 1) e = 1;
                c = grad(Math.min(1, Math.abs(x) / (half + 0.01) * 0.6 + (1 - ty) * 0.5), p[0], p[1], p[2]);
            }
            case O_FLAKE -> {
                double sym = Math.abs(((Math.atan2(y, x) / (Math.PI / 3)) % 1 + 1) % 1 - 0.5) * Math.PI / 3;
                double fx = Math.cos(sym) * r, fy = Math.sin(sym) * r;
                double a = line(fx, fy, 0, 0, 0.8, 0, 0.06, px);
                for (int i = 1; i <= 3; i++) a = Math.max(a, line(fx, fy, 0.2 * i, 0, 0.2 * i + 0.18, 0.15, 0.045, px));
                a = Math.max(a, smooth(0.16, 0.14, r));
                e = a > 0.5 ? -0.01 : 0.01;
                c = mix(p[2], p[0], a);
                return argb(a, c);
            }
            case O_BUTTERFLY -> {
                double ax = Math.abs(x);
                double e1 = ellipse(ax, y, 0.38, -0.22, 0.36, 0.3, Math.toRadians(-20));
                double e2 = ellipse(ax, y, 0.3, 0.3, 0.26, 0.22, Math.toRadians(25));
                double body = ellipse(x, y, 0, 0, 0.06, 0.5, 0);
                double eb = Math.min(e1, e2);
                e = (Math.min(eb, body) - 1) * 0.3;
                c = body < 1 ? p[2] : grad(eb, p[0], p[1], p[2]);
                if (body >= 1 && eb > 0.85) c = p[2];
            }
            case O_NOTE -> {
                double head = ellipse(x, y, -0.15, 0.45, 0.24, 0.17, Math.toRadians(-20)) - 1;
                double stem = (Math.abs(x - 0.07) < 0.06 && y > -0.6 && y < 0.45) ? -0.01 : 0.02;
                double flag = (x > 0.07 && x < 0.45 && y > -0.62 + (x - 0.07) * 0.6 && y < -0.4 + (x - 0.07) * 0.6) ? -0.01 : 0.02;
                e = Math.min(Math.min(head * 0.2, stem), flag);
                c = grad(0.5 + y * 0.5, p[1], p[2]);
            }
            case O_COIN -> {
                e = ellipse(x, y, 0, 0, 0.62, 0.62, 0) - 1;
                e *= 0.6;
                c = r > 0.52 ? p[2] : grad(0.5 + 0.5 * (x - y) * 0.8, p[1], p[0]);
                if (r < 0.52 && r > 0.47) c = p[1];
                if (r < 0.35 && Math.abs(x) < 0.05) c = p[2];
                if (r < 0.3 && Math.abs(Math.abs(y) - 0.15) < 0.04 && Math.abs(x) < 0.17) c = p[2];
            }
            case O_ORB -> {
                e = r - 0.45;
                c = grad(r / 0.45, p[0], p[1], p[2]);
                c = screen(c, 0xFFFFFF, smooth(0.15, 0, Math.hypot(x + 0.15, y + 0.15)));
            }
            case O_LEAF -> {
                double lx = x * 0.8 + y * 0.6, ly = -x * 0.6 + y * 0.8;
                double half = 0.32 * Math.sin(Math.PI * Math.max(0, Math.min(1, (lx + 0.7) / 1.4)));
                e = Math.abs(ly) - half;
                if (Math.abs(lx) > 0.7) e = Math.max(e, Math.abs(lx) - 0.7);
                c = mix(p[0], p[1], (lx + 0.7) / 1.4);
                if (Math.abs(ly) < 0.025 || Math.abs(Math.sin((lx - Math.abs(ly) * 0.8) * 14)) < 0.1) c = mix(c, p[3], 0.5);
            }
            case O_BUBBLE -> {
                e = r - 0.6;
                double rim = smooth(0.45, 0.6, r);
                double hue = (Math.atan2(y, x) / Math.PI + 1) * 0.5;
                c = mix(p[1], p[3], hue);
                double a = smooth(0.61, 0.59, r) * (0.15 + 0.75 * rim);
                c = mix(c, 0xFFFFFF, smooth(0.18, 0, Math.hypot(x + 0.22, y + 0.25)));
                a = Math.max(a, smooth(0.18, 0.05, Math.hypot(x + 0.22, y + 0.25)));
                return argb(a, c);
            }
            case O_GEM -> {
                e = CapeArt.polySdf(x, y, new double[][]{{-0.35, -0.55}, {0.35, -0.55}, {0.6, -0.25}, {0, 0.7}, {-0.6, -0.25}});
                double facet = y < -0.25 ? (Math.abs(x) < 0.2 ? 1.2 : 0.95) : (x > 0 ? 0.8 : 1.05);
                c = shade(grad(0.5 + y * 0.5, p[0], p[1], p[2]), facet);
                if (Math.abs(y + 0.25) < 0.02) c = p[3];
            }
            case O_PLANET -> {
                double body = r - 0.42;
                double band = Math.sin(y * 16 + fbm(x * 3, y * 3, seed, 2) * 2);
                int bc = mix(p[0], p[1], 0.5 + 0.5 * band);
                bc = shade(bc, 1 - smooth(0.0, 0.42, Math.hypot(x - 0.15, y + 0.15)) * 0.45);
                double rx = x * Math.cos(0.4) + y * Math.sin(0.4), ry = -x * Math.sin(0.4) + y * Math.cos(0.4);
                double rr = Math.hypot(rx / 0.85, ry / 0.22);
                double ringA = smooth(1.0, 0.95, rr) * smooth(0.62, 0.68, rr);
                boolean front = ry > 0;
                double ba = smooth(px, -px, body);
                int col = argb(ba, bc);
                int ringCol = argb(ringA * 0.9, mix(p[2], p[3], 0.3 + 0.3 * Math.sin(rr * 40)));
                return front ? over(col, ringCol) : (ba > 0.5 ? col : over(ringCol, col));
            }
            default -> { // watcher eye
                double ex = x / 0.75, ey = y / 0.42;
                double lid = Math.abs(ey) - (1 - ex * ex);
                e = lid * 0.3;
                double ir = Math.hypot(x, y);
                c = ir < 0.18 ? p[2] : ir < 0.36 ? grad(ir / 0.36, mix(p[1], 0xFFFFFF, 0.3), p[1]) : p[0];
                if (Math.hypot(x + 0.08, y + 0.08) < 0.06) c = p[3];
                if (lid > -0.08 && lid < 0.0) c = shade(p[1], 0.6);
            }
        }
        double alpha = smooth(px, -px, e);
        return alpha <= 0 ? 0 : argb(alpha, c);
    }

    // ------------------------------------------------------------------ balloons (u across, v from the top)

    private static int balloon(Design d, double u, double v, double px) {
        int[] p = d.pal;
        long seed = d.name.hashCode();
        double x = (u - 0.5) * 2, y = (v - 0.4) / 0.38; // the balloon body around y 0
        double e;
        switch (d.style) {
            case B_HEART -> e = heartSdf(x * 1.05, y * 0.95 - 0.05) * 2.5;
            case B_STAR -> e = CapeArt.starSdf(x, y + 0.05, 1.0, 0.5, 5) * 1.2;
            default -> {
                double ry = y < 0 ? 0.95 : 1.12;
                e = Math.hypot(x / 0.86, y / ry) - 1;
            }
        }
        double knotY = d.style == B_STAR ? 0.7 : d.style == B_HEART ? 0.8 : 1.12;
        double kx = x, ky = y - knotY;
        double knot = (Math.abs(kx) < 0.12 * (1 - ky / 0.15) && ky > -0.02 && ky < 0.15) ? -0.01 : 0.02;
        double str = (v > 0.4 + (knotY + 0.15) * 0.38 && Math.abs(u - 0.5 - Math.sin(v * 18) * 0.012) < 0.004) ? 1 : 0;
        if (str > 0) return argb(0.9, 0xE8E8E8);
        double alpha = smooth(px * 3, -px * 3, Math.min(e * 0.4, knot));
        if (alpha <= 0) return 0;
        int c;
        double light = 1 - smooth(0, 1.3, Math.hypot(x + 0.35, y + 0.4));
        switch (d.style) {
            case B_STRIPES -> {
                int band = (int) Math.floor((Math.atan2(x, 1.2) + 0.9) / 1.8 * 6);
                c = p[Math.floorMod(band, 4)];
            }
            case B_MELON -> {
                c = Math.sin(x * 9 / Math.max(0.3, Math.sqrt(Math.max(0.01, 1 - y * y * 0.8)))) > 0.2 ? p[1] : p[0];
            }
            case B_GALAXY -> {
                double n = fbm(x * 2 + 3, y * 2, seed, 5);
                c = grad(n, p[2], p[0], p[1]);
                if (hash((long) (u * 140), (long) (v * 140), seed) < 0.01) c = 0xFFFFFF;
            }
            case B_FOIL -> c = grad(0.5 + 0.5 * Math.sin(x * 3 + y * 5 + fbm(x * 2, y * 2, seed, 2) * 3), p[2], p[1], p[0]);
            default -> c = grad(1 - light, p[0], p[1], p[2]);
        }
        if (knot < 0) c = shade(p[2] == 0 ? c : grad(0.5, p[1], p[2]), 1);
        c = shade(c, 0.75 + 0.45 * light);
        double hl = smooth(0.18, 0.05, Math.hypot((x + 0.38) / 1.0, (y + 0.45) / 1.6));
        c = mix(c, 0xFFFFFF, hl * 0.85);
        return argb(alpha * (d.style == B_FOIL ? 1 : 0.97), c);
    }

    // ------------------------------------------------------------------ hats

    private static int hat(Design d, double u, double v, double px) {
        int[] p = d.pal;
        long seed = d.name.hashCode();
        if (d.mount == HALO) { // seen from above, a ring
            double x = (u - 0.5) * 2, y = (v - 0.5) * 2, r = Math.hypot(x, y);
            px *= 2;
            if (d.style == H_THORN) {
                double a = 0;
                int c = p[1];
                for (int i = 0; i < 3; i++) {
                    double wob = 0.74 + 0.04 * Math.sin(Math.atan2(y, x) * 5 + i * 2.1);
                    double s = smooth(0.035 + px, 0.035 - px, Math.abs(r - wob));
                    if (s > a) {
                        a = s;
                        c = shade(grad(i / 2.0, p[0], p[1]), 0.8 + 0.4 * (1 - Math.abs(r - wob) / 0.035));
                    }
                }
                double th = Math.atan2(y, x);
                double k = th / (Math.PI * 2) * 22;
                double f = k - Math.floor(k) - 0.5;
                double spikeLen = 0.12 * (1 - Math.abs(f) / 0.15);
                if (Math.abs(f) < 0.15 && (r > 0.78 && r < 0.78 + spikeLen || r < 0.7 && r > 0.7 - spikeLen)) {
                    a = 1;
                    c = p[2];
                }
                if (Math.abs(f) < 0.1 && Math.abs(r - 0.74) < 0.03 && ((int) Math.floor(k) % 5 == 0)) c = p[3];
                return argb(a, c);
            }
            double width = d.style == H_NEONRING ? 0.05 : 0.09;
            double band = smooth(width + px, width - px, Math.abs(r - 0.74));
            if (band <= 0) return 0;
            int c;
            if (d.style == H_NEONRING) {
                double core = smooth(0.02, 0.0, Math.abs(r - 0.74));
                c = mix(p[0], p[3], core * 0.7);
            } else {
                double across = (r - 0.74) / width; // -1..1
                c = grad(0.5 + 0.5 * Math.sin(across * 2.2 + Math.atan2(y, x) * 2), p[2], p[1], p[0]);
                c = shade(c, 0.85 + 0.3 * (1 - across * across));
            }
            return argb(band, c);
        }
        if (d.mount == BAND) { // wrapped around the head: u around, v from the top (bottom = the head)
            int c;
            double a;
            double k = u * 8; // eight sides
            double f = k - Math.floor(k);
            switch (d.style) {
                case H_CROWN, H_ICE -> {
                    double peak = d.style == H_ICE ? 0.05 + 0.5 * Math.pow(Math.abs(Math.sin(f * Math.PI * 2)), 3) * (0.6 + 0.4 * hash((long) (u * 16), 1, seed))
                            : 0.12 + 0.45 * Math.abs(f * 2 - 1);
                    double top = d.style == H_ICE ? 0.65 - peak : peak;
                    a = smooth(top - px, top + px, v);
                    if (d.style == H_ICE) {
                        c = mix(p[0], p[2], (v - top) / (1 - top));
                        c = shade(c, Math.abs(Math.sin(u * 60)) > 0.5 ? 1.1 : 0.9);
                    } else {
                        c = grad(0.5 + 0.5 * Math.sin(v * 9 + u * 20), p[2], p[1], p[0]);
                        if (v > 0.72) c = shade(c, 0.85);
                        double tipBall = Math.hypot((f - 0.5) * 8 * 0.125 * 8 / 4, (v - 0.14) * 1.0) ;
                        if (Math.abs(f - 0.5) > 0.4 && v < 0.2 && v > 0.04) c = p[0];
                        double jewel = Math.hypot((f - 0.5) * 0.25 * 4, (v - 0.8));
                        if (jewel < 0.09) c = jewel < 0.05 ? mix(p[3], 0xFFFFFF, 0.3) : p[3];
                        if (Math.abs(v - 0.66) < 0.02) c = p[0];
                    }
                }
                case H_FLOWERS -> {
                    a = smooth(0.62 + px, 0.6, Math.abs(v - 0.62) + 0.4) ;
                    a = smooth(0.12, 0.1, Math.abs(v - 0.65)) * 0.0;
                    c = p[2];
                    double vine = smooth(0.06, 0.04, Math.abs(v - 0.7 - 0.05 * Math.sin(u * 40)));
                    a = Math.max(a, vine);
                    for (int i = 0; i < 16; i++) {
                        double fx = (i + 0.5) / 16, fy = 0.52 + 0.08 * hash(i, 0, seed);
                        double dx = (u - fx) * 4, dy = v - fy;
                        double rr = Math.hypot(dx, dy), ang = Math.atan2(dy, dx);
                        double petal = 0.2 * (0.7 + 0.3 * Math.cos(ang * 5));
                        if (rr < petal) {
                            a = 1;
                            c = rr < 0.07 ? p[1] : (i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? p[0] : mix(p[0], 0xC08AFF, 0.6));
                        }
                    }
                }
                case H_LAUREL -> {
                    a = 0;
                    c = p[1];
                    for (int i = 0; i < 24; i++) {
                        double fx = (i + 0.5) / 24, up = i % 2 == 0 ? -1 : 1;
                        double cx = fx, cy = 0.62 + up * 0.12;
                        double rot = up * 0.6;
                        double lx = ((u - cx) * 4) * Math.cos(rot) + (v - cy) * Math.sin(rot), ly = -((u - cx) * 4) * Math.sin(rot) + (v - cy) * Math.cos(rot);
                        double half = 0.11 * Math.sin(Math.PI * Math.max(0, Math.min(1, (lx + 0.25) / 0.5)));
                        if (Math.abs(lx) < 0.25 && Math.abs(ly) < half) {
                            a = 1;
                            c = Math.abs(ly) < 0.015 ? p[0] : grad((lx + 0.25) / 0.5, p[0], p[1], p[2]);
                        }
                    }
                    if (Math.abs(v - 0.62) < 0.025) {
                        a = 1;
                        c = p[2];
                    }
                }
                default -> { // melon crown: a band of rind with seeds and melon slices as points
                    double peak = 0.15 + 0.4 * Math.abs(f * 2 - 1);
                    a = smooth(peak - px, peak + px, v);
                    c = v > 0.75 ? (Math.sin(u * 80) > 0 ? p[0] : p[1]) : v > 0.7 ? 0xE8FFD8 : p[2];
                    if (v < 0.7 && v > peak + 0.05 && Math.abs(Math.sin(u * 60)) > 0.92 && Math.abs(Math.sin(v * 30)) > 0.8) c = 0x1A0A0A;
                }
            }
            return argb(a, c);
        }
        // ears and horns: one side, the base at the bottom middle
        double x = (u - 0.5) * 2, y = v; // y 0 top .. 1 bottom
        double e;
        int c;
        switch (d.style) {
            case H_CAT -> {
                e = CapeArt.polySdf(x, y, new double[][]{{-0.55, 1.0}, {-0.1, 0.12}, {0.55, 1.0}});
                double inner = CapeArt.polySdf(x, y, new double[][]{{-0.32, 0.95}, {-0.08, 0.38}, {0.32, 0.95}});
                c = inner < 0 ? p[2] : grad(y, p[0], p[1]);
            }
            case H_FOX -> {
                e = CapeArt.polySdf(x, y, new double[][]{{-0.6, 1.0}, {0.05, 0.05}, {0.6, 1.0}});
                double inner = CapeArt.polySdf(x, y, new double[][]{{-0.35, 0.97}, {0.03, 0.35}, {0.35, 0.97}});
                c = inner < 0 ? p[2] : y < 0.3 ? p[3] : grad(y, p[0], p[1]);
            }
            case H_BUNNY -> {
                e = ellipse(x, y, 0.05, 0.5, 0.3, 0.5, Math.toRadians(8)) - 1;
                e *= 0.3;
                double inner = ellipse(x, y, 0.05, 0.52, 0.16, 0.4, Math.toRadians(8));
                c = inner < 1 ? mix(p[2], p[0], smooth(0.6, 1, inner)) : grad(y, p[0], p[1]);
            }
            case H_HORNS -> {
                // a curved horn: a thick arc that narrows to the tip
                double t = 1 - y;
                double cx = -0.2 + 0.35 * t * t;
                double half = 0.3 * (1 - t) + 0.02;
                e = Math.abs(x - cx) - half;
                if (y < 0.03) e = Math.max(e, 0.03 - y);
                c = grad(t, p[0], p[1], p[2]);
                c = shade(c, 0.85 + 0.3 * (1 - Math.abs((x - cx) / (half + 0.001))));
                if (Math.sin(t * 30) > 0.85) c = shade(c, 0.8);
            }
            default -> { // antlers
                double best = 0;
                best = Math.max(best, line(x, y, -0.1, 1.0, 0.0, 0.1, 0.07, px));
                best = Math.max(best, line(x, y, -0.06, 0.65, 0.45, 0.35, 0.05, px));
                best = Math.max(best, line(x, y, 0.3, 0.43, 0.55, 0.12, 0.04, px));
                best = Math.max(best, line(x, y, -0.03, 0.38, -0.4, 0.12, 0.045, px));
                best = Math.max(best, line(x, y, 0.0, 0.1, 0.2, -0.0, 0.035, px));
                c = grad(1 - y, p[1], p[0], p[3]);
                return argb(best, shade(c, 0.9 + 0.2 * fbm(x * 20, y * 20, seed, 2)));
            }
        }
        double alpha = smooth(px * 2, -px * 2, e);
        return alpha <= 0 ? 0 : argb(alpha, c);
    }

    // ------------------------------------------------------------------ pets (-1..1, a cute face in the middle)

    private static double circle(double x, double y, double cx, double cy, double r) {
        return Math.hypot(x - cx, y - cy) - r;
    }

    private static double box(double x, double y, double cx, double cy, double hw, double hh, double r) {
        double qx = Math.abs(x - cx) - hw + r, qy = Math.abs(y - cy) - hh + r;
        return Math.hypot(Math.max(qx, 0), Math.max(qy, 0)) + Math.min(Math.max(qx, qy), 0) - r;
    }

    private static int pet(Design d, double u, double v, double px) {
        int[] p = d.pal;
        double x = (u - 0.5) * 2, y = (v - 0.5) * 2;
        px *= 2;
        double ax = Math.abs(x);
        double body; // the main shape
        double extra = 9; // ears, wings and other parts drawn in the second colour
        double faceY = 0.08;
        switch (d.style) {
            case PET_GHOST -> {
                body = Math.min(circle(x, y, 0, -0.1, 0.55), box(x, y, 0, 0.25, 0.55, 0.35, 0.05));
                double wave = 0.62 + 0.07 * Math.sin(x * 14);
                if (y > wave) body = Math.max(body, y - wave);
            }
            case PET_SLIME -> {
                body = box(x, y, 0, 0.1, 0.6, 0.5, 0.18);
                faceY = 0.12;
            }
            case PET_BAT -> {
                body = circle(x, y, 0, 0.05, 0.42);
                double wx = ax - 0.4, wy = y + 0.05;
                double wing = wx > 0 && wx < 0.55 && wy > -0.3 + wx * 0.3 && wy < 0.15 - 0.25 * Math.abs(Math.sin(wx * 9)) ? -0.01 : 0.02;
                double ear = CapeArt.polySdf(ax, y, new double[][]{{0.12, -0.3}, {0.32, -0.62}, {0.36, -0.22}});
                extra = Math.min(wing, ear);
            }
            case PET_DRONE -> {
                body = circle(x, y, 0, 0.05, 0.42);
                double arm = box(ax, y, 0.55, -0.15, 0.2, 0.03, 0.02);
                double rotor = Math.hypot((ax - 0.72) / 0.22, (y + 0.24) / 0.05) - 1;
                extra = Math.min(arm, rotor * 0.05);
            }
            case PET_JELLY -> {
                body = Math.max(circle(x, y, 0, 0.05, 0.55), y - 0.15);
                double tent = 9;
                for (int i = -2; i <= 2; i++) {
                    double tx = i * 0.18 + 0.04 * Math.sin(y * 12 + i);
                    if (y > 0.1 && y < 0.85 - Math.abs(i) * 0.08) tent = Math.min(tent, Math.abs(x - tx) - 0.035);
                }
                extra = tent;
                faceY = -0.12;
            }
            case PET_CLOUD -> {
                body = Math.min(Math.min(circle(x, y, -0.3, 0.12, 0.33), circle(x, y, 0.3, 0.12, 0.33)), Math.min(circle(x, y, 0, -0.08, 0.42), box(x, y, 0, 0.25, 0.6, 0.2, 0.18)));
                faceY = 0.12;
            }
            case PET_STAR -> body = CapeArt.starSdf(x, y + 0.04, 0.85, 0.42, 5);
            case PET_CAT -> {
                body = circle(x, y, 0, 0.1, 0.55);
                extra = CapeArt.polySdf(ax, y, new double[][]{{0.18, -0.3}, {0.45, -0.72}, {0.55, -0.15}});
            }
            case PET_BUNNY -> {
                body = circle(x, y, 0, 0.22, 0.5);
                extra = Math.hypot((ax - 0.2) / 0.12, (y + 0.45) / 0.38) - 1;
                extra *= 0.12;
                faceY = 0.25;
            }
            case PET_PENGUIN -> {
                body = Math.hypot(x / 0.5, (y - 0.05) / 0.72) - 1;
                body *= 0.5;
                extra = Math.hypot((ax - 0.5) / 0.1, (y - 0.15) / 0.3) - 1;
                extra *= 0.1;
            }
            case PET_DRAGON -> {
                body = circle(x, y, 0, 0.1, 0.5);
                double horn = CapeArt.polySdf(ax, y, new double[][]{{0.2, -0.3}, {0.38, -0.75}, {0.4, -0.28}});
                double wing = CapeArt.polySdf(ax, y, new double[][]{{0.4, 0.0}, {0.85, -0.35}, {0.78, 0.05}, {0.88, 0.2}, {0.45, 0.25}});
                extra = Math.min(horn, wing);
            }
            case PET_OWL -> {
                body = Math.hypot(x / 0.55, (y - 0.08) / 0.62) - 1;
                body *= 0.5;
                extra = CapeArt.polySdf(ax, y, new double[][]{{0.2, -0.38}, {0.45, -0.7}, {0.48, -0.25}});
                faceY = -0.02;
            }
            case PET_BEE -> {
                body = Math.hypot(x / 0.55, (y - 0.1) / 0.45) - 1;
                body *= 0.45;
                extra = Math.hypot((ax - 0.25) / 0.22, (y + 0.42) / 0.16) - 1;
                extra *= 0.15;
            }
            case PET_UFO -> {
                double dome = Math.max(circle(x, y, 0, 0.0, 0.38), y - 0.05);
                double disc = Math.hypot(x / 0.8, (y - 0.12) / 0.18) - 1;
                body = dome;
                extra = disc * 0.15;
                faceY = -0.12;
            }
            case PET_FISH -> {
                body = Math.hypot((x + 0.1) / 0.55, y / 0.42) - 1;
                body *= 0.42;
                extra = CapeArt.polySdf(x, y, new double[][]{{0.4, 0.0}, {0.85, -0.35}, {0.85, 0.35}});
            }
            default -> body = Math.min(circle(x, y, 0, 0.1, 0.58), circle(x, y, 0, 0.35, 0.5)); // blob and melon
        }
        int result = 0;
        // second colour parts behind the body
        if (extra < px * 2) {
            int ec = d.style == PET_DRONE || d.style == PET_UFO ? p[1] : d.style == PET_BEE ? argbRgb(0xE8F8FF) : d.style == PET_JELLY ? p[2] : p[1];
            if (d.style == PET_BUNNY || d.style == PET_CAT) {
                double inner = d.style == PET_BUNNY ? Math.hypot((ax - 0.2) / 0.06, (y + 0.45) / 0.28) : CapeArt.polySdf(ax, y, new double[][]{{0.24, -0.3}, {0.43, -0.6}, {0.48, -0.22}}) < 0 ? 0 : 2;
                ec = inner < 1 ? p[2] : p[0];
            }
            if (d.style == PET_UFO) ec = mix(p[0], p[1], 0.5 + y);
            double a = smooth(px * 1.5, -px * 1.5, extra) * (d.style == PET_BEE ? 0.75 : 1);
            result = argb(a, shade(ec, 0.95));
            if (d.style == PET_UFO && Math.abs(y - 0.16) < 0.03 && Math.abs(Math.sin(x * 18)) > 0.8 && extra < 0) result = argb(1, p[2]);
        }
        if (body > px * 2) return result;
        double light = 1 - smooth(0, 1.4, Math.hypot(x + 0.3, y + 0.35));
        int c = mix(p[1], p[0], 0.35 + 0.65 * light);
        switch (d.style) {
            case PET_MELON -> {
                if (Math.sin(x * 11 / Math.max(0.35, Math.sqrt(Math.max(0.05, 1 - y * y)))) > 0.35) c = shade(p[1], 0.9 + 0.2 * light);
            }
            case PET_BEE -> {
                if (Math.sin((x + 0.1) * 12) > 0.3 && ax > 0.15) c = p[1];
            }
            case PET_PENGUIN -> {
                if (Math.hypot(x / 0.34, (y - 0.15) / 0.55) < 1) c = mix(p[2], 0xE0E0E0, 1 - light);
            }
            case PET_OWL -> {
                if (Math.hypot(x / 0.32, (y - 0.3) / 0.3) < 1 && Math.sin(y * 40) > 0) c = shade(p[2], 0.9);
            }
            case PET_FISH -> {
                if (Math.abs(Math.sin((x + 0.1) * 9)) < 0.25 && Math.abs(x + 0.1) > 0.1) c = p[2];
            }
            case PET_UFO -> c = mix(p[2], 0xFFFFFF, 0.3 * light);
            default -> {
            }
        }
        double edge = smooth(-px * 6, 0, body); // a soft darker outline
        c = mix(c, shade(p[1], 0.6), edge * 0.8);
        c = mix(c, 0xFFFFFF, smooth(0.16, 0.02, Math.hypot(x + 0.28, y + 0.22 + (faceY - 0.08))) * 0.55);
        // the face
        double ey = faceY - 0.02, ex = 0.2, er = 0.1;
        if (d.style == PET_OWL) {
            ex = 0.22;
            er = 0.15;
        }
        for (int side = -1; side <= 1; side += 2) {
            double dx = x - side * ex, dy = y - ey;
            double eye = Math.hypot(dx, dy * 0.85);
            if (d.style == PET_OWL && eye < er + 0.05) c = mix(c, 0xFFF4D8, smooth(er + 0.05, er + 0.04, eye));
            if (eye < er + px) {
                double ea = smooth(er + px, er - px, eye);
                int ecol = p[3];
                if (Math.hypot(dx + 0.035, dy + 0.04) < er * 0.38) ecol = 0xFFFFFF;
                if (d.style == PET_DRONE || d.style == PET_UFO) ecol = mix(p[2], 0xFFFFFF, Math.hypot(dx + 0.035, dy + 0.04) < er * 0.38 ? 0.8 : 0);
                c = mix(c, ecol, ea);
            }
            // blush
            double blush = Math.hypot((x - side * (ex + 0.14)) / 0.09, (y - ey - 0.13) / 0.05);
            if (blush < 1 && d.style != PET_DRONE && d.style != PET_UFO) c = mix(c, 0xFF7A9A, 0.45 * (1 - blush));
        }
        // a small smile
        double my = ey + 0.13;
        double mr = Math.hypot(x, (y - my + 0.06) * 1.2);
        if (y > my - 0.04 && Math.abs(mr - 0.08) < 0.018 && Math.abs(x) < 0.07 && d.style != PET_DRONE) c = mix(c, p[3], 0.85);
        double alpha = smooth(px * 1.5, -px * 1.5, body);
        if (d.style == PET_GHOST || d.style == PET_JELLY) alpha *= 0.9;
        return over(result, argb(alpha, c));
    }

    private static int argbRgb(int rgb) {
        return rgb;
    }

    // ------------------------------------------------------------------ back items (x -0.5..0.5, y -1 top .. 1 bottom)

    private static int back(Design d, double u, double v, double px) {
        int[] p = d.pal;
        double x = u - 0.5, y = (v - 0.5) * 2;
        px *= 2;
        long seed = d.name.hashCode();
        int result = 0;
        switch (d.style) {
            case K_SWORD, K_GREATSWORD, K_KATANA, K_SPEAR, K_AXE, K_SCYTHE, K_STAFF -> {
                boolean katana = d.style == K_KATANA;
                double bladeW = d.style == K_GREATSWORD ? 0.16 : katana ? 0.06 : 0.1;
                double curve = katana ? 0.08 * (y + 1) * (y + 1) * 0.5 : 0;
                // the grip (and the long shaft of spear, axe, scythe and staff)
                boolean pole = d.style == K_SPEAR || d.style == K_AXE || d.style == K_SCYTHE || d.style == K_STAFF;
                double gripTop = pole ? -0.75 : 0.45, gripBottom = pole ? 0.98 : 0.88;
                double gw = pole ? 0.035 : 0.045;
                if (Math.abs(x) < gw && y > gripTop && y < gripBottom) {
                    int c = shade(p[2], 0.85 + 0.3 * (1 - Math.abs(x) / gw));
                    if (!pole && Math.sin(y * 70) > 0.5) c = shade(c, 0.75);
                    result = argb(1, c);
                }
                if (!pole) {
                    // guard and pommel
                    if (Math.abs(y - 0.42) < 0.035 && Math.abs(x) < (katana ? 0.1 : 0.24)) result = argb(1, shade(p[3], 0.9 + 0.2 * (0.42 - y) * 10));
                    if (Math.hypot(x, y - 0.92) < 0.065) result = argb(1, mix(p[3], 0xFFFFFF, smooth(0.04, 0, Math.hypot(x + 0.02, y - 0.9)) * 0.6));
                    // the blade
                    double bx = x - curve;
                    double tipY = -0.95;
                    double half = bladeW * (y < tipY + 0.2 ? Math.max(0, (y - tipY) / 0.2) : 1);
                    if (y > tipY && y < 0.4 && Math.abs(bx) < half + px) {
                        double edge = Math.abs(bx) / Math.max(half, 1e-4);
                        int c = grad(edge, p[0], p[1]);
                        if (Math.abs(bx) < 0.008 && !katana) c = shade(p[1], 0.85);
                        if (katana && bx > half * 0.5) c = mix(p[0], 0xFFFFFF, 0.4);
                        c = mix(c, 0xFFFFFF, smooth(0.12, 0, Math.abs(bx + half * 0.4)) * 0.25);
                        result = argb(smooth(half + px, half - px, Math.abs(bx)), c);
                    }
                } else if (d.style == K_SPEAR) {
                    double t = (y + 1) / 0.35;
                    double half = 0.09 * Math.sin(Math.PI * Math.max(0, Math.min(1, t)));
                    if (t > 0 && t < 1 && Math.abs(x) < half) result = argb(1, grad(Math.abs(x) / half, p[0], p[1]));
                    if (Math.abs(y + 0.62) < 0.05 && Math.abs(x) < 0.05 + 0.04 * Math.sin((y + 0.67) * 30)) result = argb(1, p[3]);
                } else if (d.style == K_AXE) {
                    double hx = x - 0.04, hy = y + 0.62;
                    double r = Math.hypot(hx * 1.2, hy);
                    if (hx > 0 && r < 0.3 && Math.abs(hy) < 0.28 - hx * 0.3 + 0.12 * hx / 0.3) {
                        int c = grad(Math.min(1, r / 0.3), p[1], p[0]);
                        if (r > 0.27) c = mix(p[0], 0xFFFFFF, 0.5);
                        result = argb(1, c);
                    }
                    if (hx < 0 && hx > -0.18 && Math.abs(hy) < 0.08 + hx * 0.2) result = argb(1, p[1]);
                    if (Math.abs(y + 0.62) < 0.1 && Math.abs(x) < 0.05) result = argb(1, p[3]);
                } else if (d.style == K_SCYTHE) {
                    double cx = 0.15, cy = -0.55;
                    double rr = Math.hypot(x - cx, (y - cy) * 0.9), ang = Math.atan2(y - cy, x - cx);
                    double thick = 0.09 * Math.max(0, (ang + 3.1) / 1.6);
                    if (ang < -1.4 && ang > -3.1 && rr > 0.38 - thick && rr < 0.38) {
                        int c = grad((0.38 - rr) / Math.max(thick, 1e-3), mix(p[0], 0xFFFFFF, 0.4), p[1]);
                        result = argb(1, c);
                    }
                    if (Math.abs(y + 0.72) < 0.03 && Math.abs(x) < 0.07) result = argb(1, p[3]);
                } else { // staff: a twisted top holding a glowing orb
                    double orb = Math.hypot(x, y + 0.82);
                    if (Math.abs(x + 0.05 * Math.sin(y * 20)) < 0.04 && y > -0.75 && y < -0.6) result = argb(1, p[1]);
                    if (orb < 0.13) {
                        int c = grad(orb / 0.13, mix(p[3], 0xFFFFFF, 0.6), p[2]);
                        result = argb(smooth(0.13, 0.12, orb), c);
                    }
                }
            }
            case K_BOW -> {
                double r = Math.hypot((x + 0.55) * 1.0, y * 0.5);
                double arc = Math.abs(r - 0.82);
                if (arc < 0.035 && x > -0.15) {
                    int c = grad(arc / 0.035, p[0], p[1]);
                    if (Math.abs(y) < 0.12) c = p[2];
                    result = argb(smooth(0.035, 0.03, arc), c);
                }
                double sx = -0.18 + 0.0;
                if (Math.abs(x - sx) < 0.006 && Math.abs(y) < 0.9) result = argb(0.9, p[3]);
            }
            case K_SHIELD -> {
                double half = 0.42 * (y < 0.1 ? 1 : Math.sqrt(Math.max(0, 1 - Math.pow((y - 0.1) / 0.62, 2))));
                if (y > -0.62 && y < 0.72 && Math.abs(x) < half) {
                    double edge = half - Math.abs(x);
                    double top = y + 0.62;
                    boolean rim = edge < 0.04 || top < 0.04 || (y > 0.1 && Math.hypot(x / 0.42, (y - 0.1) / 0.62) > 0.9);
                    int c = rim ? shade(p[2], 0.9 + 0.2 * Math.sin(y * 20)) : (x < 0 ^ y > 0.05) ? p[0] : p[1];
                    double e = CapeArt.starSdf(x, y - 0.05, 0.16, 0.07, 5);
                    if (!rim && e < 0) c = p[2];
                    c = shade(c, 0.85 + 0.25 * (1 - (y + 0.62) / 1.34));
                    result = argb(1, c);
                }
            }
            case K_ROUNDSHIELD -> {
                double r = Math.hypot(x, y * 0.5) / 0.45;
                if (r < 1) {
                    int c = r > 0.88 ? shade(p[2], 1.1) : (Math.sin(Math.atan2(y * 0.5, x) * 8) > 0.2 ? p[0] : p[1]);
                    if (r < 0.2) c = mix(p[3], 0xFFFFFF, smooth(0.15, 0, r) * 0.6);
                    c = shade(c, 0.85 + 0.3 * (1 - r));
                    result = argb(smooth(1, 0.97, r), c);
                }
            }
            case K_GUITAR -> {
                double b1 = Math.hypot(x / 0.36, (y - 0.5) / 0.22), b2 = Math.hypot(x / 0.28, (y - 0.12) / 0.18);
                boolean body = b1 < 1 || b2 < 1;
                if (Math.abs(x) < 0.04 && y > -0.85 && y < 0.2) result = argb(1, shade(p[2], 1.3));
                if (Math.abs(x) < 0.07 && y > -0.98 && y < -0.82) result = argb(1, p[2]);
                if (body) {
                    int c = grad(Math.min(1, Math.min(b1, b2)), p[0], p[1]);
                    if (Math.hypot(x, (y - 0.3) / 1.0) < 0.08) c = 0x140C08;
                    if (Math.abs(y - 0.55) < 0.02 && Math.abs(x) < 0.12) c = p[2];
                    result = argb(1, c);
                }
                if (Math.abs(Math.abs(x) - 0.015) < 0.004 && y > -0.85 && y < 0.55) result = argb(1, p[3]);
            }
            case K_BACKPACK -> {
                double e = box(x, y, 0, 0.1, 0.38, 0.62, 0.12);
                if (e < 0) {
                    int c = shade(p[0], 0.85 + 0.25 * (1 - (y + 0.5) / 1.3));
                    if (box(x, y, 0, 0.42, 0.26, 0.2, 0.06) < 0) c = shade(p[1], 1.05);
                    if (Math.abs(y + 0.25) < 0.035) c = p[2];
                    if (Math.abs(Math.abs(x) - 0.22) < 0.03 && y < 0.72) c = shade(p[2], 0.9);
                    if (Math.hypot(x, y - 0.3) < 0.03) c = p[3];
                    result = argb(smooth(0, -px, e), c);
                }
            }
            default -> { // jetpack: two tanks and flames
                for (int side = -1; side <= 1; side += 2) {
                    double e = box(x, y, side * 0.2, -0.05, 0.16, 0.6, 0.14);
                    if (e < 0) {
                        int c = grad(0.5 + 0.5 * Math.sin((x - side * 0.2) * 14), p[2], p[1], p[0]);
                        if (Math.abs(y + 0.35) < 0.03) c = p[3];
                        result = argb(1, c);
                    }
                    double fy = (y - 0.55) / 0.42, fx = (x - side * 0.2) / 0.11;
                    if (fy > 0 && fy < 1 && Math.abs(fx) < 1 - fy) {
                        double heat = 1 - fy - Math.abs(fx) * 0.5 + 0.2 * (fbm(x * 20, y * 10, seed, 2) - 0.5);
                        result = argb(Math.min(1, heat * 1.5), grad(1 - Math.min(1, heat), 0xFFF4C0, p[3], 0xC02010));
                    }
                }
                if (box(x, y, 0, -0.1, 0.08, 0.4, 0.03) < 0) result = argb(1, shade(p[1], 0.8));
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ above the head (x -1..1, y -0.75..0.75)

    private static double cloudSdf(double x, double y) {
        return Math.min(Math.min(Math.min(circle(x, y, -0.42, 0.05, 0.3), circle(x, y, 0.42, 0.08, 0.28)),
                Math.min(circle(x, y, -0.05, -0.15, 0.42), circle(x, y, 0.25, -0.05, 0.32))), box(x, y, 0, 0.2, 0.7, 0.18, 0.18));
    }

    private static int overhead(Design d, double u, double v, double px) {
        int[] p = d.pal;
        double x = (u - 0.5) * 2, y = (v - 0.5) * 1.5;
        px *= 2;
        switch (d.style) {
            case OH_SUN -> {
                double r = Math.hypot(x, y);
                double rays = r < 0.62 && r > 0.4 && Math.pow(Math.abs(Math.cos(Math.atan2(y, x) * 6)), 4) > 1 - (0.62 - r) / 0.22 ? 1 : 0;
                if (r < 0.36) {
                    int c = grad(r / 0.36, p[3], p[0], p[1]);
                    return argb(smooth(0.36, 0.35, r), c);
                }
                return rays > 0 ? argb(0.95, p[1]) : 0;
            }
            case OH_MOON -> {
                double e = Math.max(circle(x, y, 0, 0, 0.42), -circle(x, y, 0.2, -0.12, 0.36));
                int result = 0;
                for (double[] s : new double[][]{{0.55, -0.45, 0.07}, {0.7, 0.2, 0.05}, {-0.6, 0.45, 0.05}}) {
                    double st = CapeArt.starSdf(x - s[0], y - s[1], s[2], s[2] * 0.42, 4);
                    if (st < 0) result = argb(1, p[2]);
                }
                if (e < px) result = argb(smooth(px, -px, e), shade(p[0], 0.9 + 0.2 * fbm(x * 8, y * 8, 5, 3)));
                return result;
            }
            case OH_RAINBOW -> {
                double r = Math.hypot(x, (y - 0.55) * 1.1);
                int result = 0;
                if (r > 0.5 && r < 0.9 && y < 0.55) {
                    int c = java.awt.Color.HSBtoRGB((float) ((0.9 - r) / 0.45), 0.7f, 1f) & 0xFFFFFF;
                    result = argb(0.9, c);
                }
                for (int side = -1; side <= 1; side += 2) {
                    double e = Math.min(Math.min(circle(x, y, side * 0.7, 0.5, 0.17), circle(x, y, side * 0.55, 0.55, 0.13)), circle(x, y, side * 0.85, 0.55, 0.13));
                    if (e < px) result = argb(1, mix(p[1], p[0], 1 - (y - 0.35) * 2));
                }
                return result;
            }
            case OH_THOUGHT -> {
                double e = Math.min(Math.min(circle(x, y, -0.35, -0.1, 0.32), circle(x, y, 0.3, -0.12, 0.35)), Math.min(circle(x, y, 0, -0.3, 0.35), box(x, y, 0, 0.0, 0.62, 0.22, 0.2)));
                e = Math.min(e, Math.min(circle(x, y, -0.3, 0.45, 0.09), circle(x, y, -0.45, 0.62, 0.05)));
                if (e > px) return 0;
                int c = mix(p[1], p[0], 0.4 + 0.6 * (1 - (y + 0.5)));
                c = mix(c, shade(p[1], 0.7), smooth(-px * 6, 0, e) * 0.8);
                for (int i = -1; i <= 1; i++) if (Math.hypot(x - i * 0.22, y + 0.1) < 0.06) c = p[2];
                return argb(smooth(px, -px, e), c);
            }
            default -> { // clouds: rain, snow, storm and the love cloud
                double e = cloudSdf(x, y);
                int result = 0;
                if (e < px) {
                    double light = 1 - smooth(-0.6, 0.4, y);
                    int c = mix(p[1], p[0], light);
                    c = shade(c, 0.92 + 0.12 * fbm(x * 6, y * 6, d.name.hashCode(), 3));
                    c = mix(c, shade(p[1], 0.75), smooth(-px * 8, 0, e) * 0.7);
                    result = argb(smooth(px, -px, e), c);
                    if (d.style == OH_HEART) {
                        double h = heartSdf((x) / 0.32, (y + 0.02) / 0.32) * 0.32;
                        if (h < 0) result = argb(1, grad(0.5 + y, p[2], p[3]));
                    }
                }
                if (d.style == OH_STORM) {
                    double[][] bolt = {{0.08, 0.25}, {-0.1, 0.5}, {0.02, 0.5}, {-0.08, 0.75}, {0.14, 0.44}, {0.03, 0.44}, {0.15, 0.25}};
                    if (CapeArt.polySdf(x, y, bolt) < 0 && y > 0.25) result = argb(1, p[2]);
                }
                return result;
            }
        }
    }

    // ------------------------------------------------------------------ footprints (v from the toes to the heel)

    /** A heart about one unit tall, the point at the bottom (y grows downwards). */
    static double heartSdf(double x, double y) {
        double c1 = Math.hypot(x + 0.3, y + 0.22) - 0.36, c2 = Math.hypot(x - 0.3, y + 0.22) - 0.36;
        double tri = CapeArt.polySdf(x, y, new double[][]{{-0.64, -0.08}, {0.64, -0.08}, {0, 0.72}});
        return Math.min(Math.min(c1, c2), tri);
    }

    private static int print(Design d, double u, double v, double px) {
        int[] p = d.pal;
        double x = u - 0.5, y = (v - 0.5) * 2; // x -0.5..0.5, y -1 (toes) .. 1 (heel)
        px *= 2;
        double e;
        int c = p[0];
        switch (d.style) {
            case P_PAW -> {
                e = Math.hypot(x / 0.34, (y - 0.3) / 0.32) - 1;
                e *= 0.3;
                for (double[] t : new double[][]{{-0.3, -0.18}, {-0.11, -0.45}, {0.11, -0.45}, {0.3, -0.18}})
                    e = Math.min(e, Math.hypot(x - t[0], y - t[1]) - 0.12);
            }
            case P_BOOT -> {
                e = Math.min((Math.hypot(x / 0.4, (y + 0.3) / 0.62) - 1) * 0.35, (Math.hypot(x / 0.3, (y - 0.66) / 0.3) - 1) * 0.3);
                if (e < 0 && Math.sin(y * 34) > 0.55) c = shade(p[1], 1.25);
            }
            case P_MELON -> {
                double rr = Math.hypot(x / 0.42, y / 0.9);
                e = (rr - 1) * 0.4;
                c = rr > 0.88 ? p[1] : rr > 0.8 ? 0xE8FFD8 : p[2];
                if (rr < 0.7 && Math.abs(Math.sin(Math.atan2(y, x * 2) * 6)) > 0.95 && Math.abs(rr - 0.45) < 0.08) c = p[3];
            }
            case P_HEART -> {
                e = heartSdf(x / 0.48, y / 0.9) * 0.45;
                c = grad(0.5 + y * 0.5, p[0], p[1]);
            }
            case P_FLAME -> {
                double ty = (y + 1) / 2;
                double half = 0.36 * Math.pow(ty, 0.7) * (ty < 0.8 ? 1 : (1 - ty) / 0.2) * (0.8 + 0.4 * fbm(x * 6, y * 3, 3, 3));
                e = Math.abs(x) - half;
                c = grad(Math.abs(x) / (half + 0.01) * 0.6 + (1 - ty) * 0.6, p[0], p[1], p[2]);
            }
            default -> {
                e = CapeArt.starSdf(x, y, 0.48, 0.21, 5);
                c = grad(Math.hypot(x, y) / 0.48, p[2], p[0], p[1]);
            }
        }
        double alpha = smooth(px, -px, e);
        if (d.style == P_PAW || d.style == P_BOOT) alpha *= 0.85;
        return alpha <= 0 ? 0 : argb(alpha, c);
    }
}
