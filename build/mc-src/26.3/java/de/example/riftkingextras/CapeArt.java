package de.example.riftkingextras;

/**
 * The high resolution MelonClient capes, painted in code: no picture files in the jar, any size.
 * Pure math (no Minecraft classes), so the same code makes the previews outside the game.
 * A design paints the outside of the cape in "face space": x from 0 to 0.625 (left to right), y from 0 (neck) to 1 (hem).
 */
public final class CapeArt {
    private CapeArt() {}

    /** One cape: a name, a painting style, a palette and a variant number that the style may use. */
    public record Design(String name, int style, int variant, int[] pal) {}

    static final int NIGHT = 0, AURORA = 1, NEBULA = 2, MOUNTAINS = 3, SYNTH = 4, OCEAN = 5, FLAMES = 6, LAVA = 7, CRYSTAL = 8,
            GLASS = 9, MARBLE = 10, CIRCUIT = 11, HEX = 12, TOPO = 13, FOREST = 14, BLOSSOM = 15, SCALES = 16, CREST = 17,
            PLASMA = 18, MELON = 19, STORM = 20, TIGER = 21, LEOPARD = 22, CAMO = 23, PLAID = 24, SPLATTER = 25, GLITCH = 26,
            KINTSUGI = 27, SPIRAL = 28, RAIN = 29;

    static final String[] STYLE_NAMES = {"Night sky", "Aurora", "Nebula", "Mountains", "Synthwave", "Ocean", "Flames", "Lava",
            "Crystal", "Stained glass", "Marble", "Circuit", "Hex", "Topography", "Forest", "Blossom", "Scales", "Crest", "Plasma", "Melon",
            "Storm", "Tiger", "Leopard", "Camo", "Plaid", "Splatter", "Glitch", "Kintsugi", "Spiral", "Rain"};

    /** Shared colour sets for the generated designs: darkest, dark, bright, light. */
    static final String[] PAL_NAMES = {"Crimson", "Azure", "Emerald", "Amethyst", "Sunset", "Ocean", "Toxic", "Gold", "Frost", "Rose",
            "Midnight", "Coral", "Mint", "Lava", "Royal", "Cyber", "Candy", "Forest", "Desert", "Storm", "Sakura", "Void", "Copper",
            "Jade", "Lemon", "Peach", "Ice", "Blood", "Lime", "Pastel"};
    static final int[][] PALS = {
            {0x1A0408, 0x6A0A14, 0xE0203A, 0xFFB0B8}, {0x040A1A, 0x0A2A6A, 0x2F7AFF, 0xBFE0FF}, {0x03140A, 0x0A4A2A, 0x2BD67B, 0xC8FFD8},
            {0x0C0418, 0x3A1A6A, 0x9A5CE0, 0xE6C8FF}, {0x1A0A20, 0x8A2A5A, 0xFF7A3A, 0xFFE0A0}, {0x02101A, 0x0A3A5A, 0x18B4C8, 0xC8F4FF},
            {0x081004, 0x2A5A0A, 0x9AFF2B, 0xEAFFB0}, {0x1A1004, 0x6A4A10, 0xE8B030, 0xFFF0B0}, {0x0A1A2A, 0x3A6A8A, 0x8FE3FF, 0xFFFFFF},
            {0x1A0810, 0x7A2A4A, 0xFF7AA8, 0xFFE0EC}, {0x02030A, 0x0B1440, 0x3A4A9A, 0xD8E0FF}, {0x1A0806, 0x8A3A2A, 0xFF7A5A, 0xFFD8C8},
            {0x041410, 0x1A5A4A, 0x5AE0B0, 0xE0FFF4}, {0x0A0200, 0x6A1000, 0xFF5A00, 0xFFE070}, {0x0A0420, 0x2A1060, 0x6A3AE0, 0xFFD860},
            {0x05000F, 0x3A0A6A, 0xFF2BD6, 0x00E5FF}, {0x2A0A2A, 0xC04A9A, 0xFF9AD8, 0xFFF0FA}, {0x040C06, 0x1A3A1A, 0x4A8A3A, 0xC8E8A0},
            {0x2A1408, 0x8A5A2A, 0xE0A860, 0xFFF0C8}, {0x0A0C10, 0x2A3440, 0x6A7A8A, 0xE8F0F8}, {0x2A1018, 0xA05A7A, 0xFFA8C8, 0xFFF0F4},
            {0x000000, 0x14081E, 0x5A2A8A, 0xC08AFF}, {0x140804, 0x6A3014, 0xD0783A, 0xFFD0A0}, {0x041410, 0x0A5A40, 0x3AB088, 0xC8FFE8},
            {0x1A1604, 0x7A6A0A, 0xF0D830, 0xFFFCC8}, {0x2A140A, 0xC0704A, 0xFFB088, 0xFFF0E4}, {0x0A1420, 0x5A8AB0, 0xB8E8FF, 0xFFFFFF},
            {0x0A0000, 0x3A0004, 0x8A0010, 0xFF4A4A}, {0x020A02, 0x0A3A0A, 0x7DFF2B, 0xF0FFD0}, {0x3A3A5A, 0xA0A8E0, 0xFFC8E8, 0xFFFFF0},
    };

    /** A generic colour set put in the order a cape style expects. */
    static int[] capePal(int style, int[] g) {
        int d = g[0], m = g[1], b = g[2], l = g[3];
        return switch (style) {
            case MOUNTAINS -> new int[]{l, b, m, d};
            case SYNTH -> new int[]{d, b, l, mix(b, l, 0.5)};
            case OCEAN -> new int[]{l, b, m, mix(l, 0xFFFFFF, 0.5)};
            case LAVA -> new int[]{shade(d, 1.6), b, l, shade(m, 0.5)};
            case CRYSTAL -> new int[]{l, b, m, 0xFFFFFF};
            case MARBLE -> new int[]{l, mix(l, b, 0.4), m, b};
            case CIRCUIT -> new int[]{d, shade(m, 0.6), b, l};
            case FOREST -> new int[]{mix(d, m, 0.6), b, shade(d, 0.6), l};
            case BLOSSOM -> new int[]{mix(l, 0xFFFFFF, 0.6), l, d, b};
            case CREST -> new int[]{m, d, 0xE8C060, l};
            case MELON -> new int[]{m, mix(m, b, 0.5), b, d};
            case TOPO -> new int[]{d, m, b, l};
            default -> new int[]{d, m, b, l};
        };
    }

    private static Design d(String name, int style, int variant, int... pal) {
        return new Design(name, style, variant, pal);
    }

    /** All 100 designs, five per style. */
    private static final Design[] BASE = {
            d("Midnight Moon", NIGHT, 0, 0x05071A, 0x101A45, 0x2B3A7A, 0xF4EED0),
            d("Twilight", NIGHT, 1, 0x120A2A, 0x3A1F5C, 0xC0587A, 0xFFE3B0),
            d("Blood Moon", NIGHT, 2, 0x0A0306, 0x2A0812, 0x6A1426, 0xFF5A4A),
            d("Polar Night", NIGHT, 3, 0x02101A, 0x0B2A3F, 0x2F6F8F, 0xDDF6FF),
            d("Emerald Night", NIGHT, 4, 0x020D08, 0x0A2A1C, 0x1F6B47, 0xC8FFD9),

            d("Northern Lights", AURORA, 0, 0x020812, 0x0B1F33, 0x2BFFA0, 0x2FC9FF),
            d("Violet Aurora", AURORA, 1, 0x07041A, 0x180F3A, 0xB46BFF, 0xFF6BD5),
            d("Solar Wind", AURORA, 2, 0x0A0510, 0x22102A, 0xFFB03A, 0xFF4A6E),
            d("Glacier Aurora", AURORA, 3, 0x03101C, 0x0D2C44, 0x8FF3FF, 0xE8FFFF),
            d("Rift Aurora", AURORA, 4, 0x08031A, 0x1C0B33, 0x7A5CFF, 0x2BD67B),

            d("Andromeda", NEBULA, 0, 0x03030C, 0x2A1659, 0xD65CFF, 0x5CC8FF),
            d("Crimson Nebula", NEBULA, 1, 0x070204, 0x4A0A1E, 0xFF3D5A, 0xFFB35C),
            d("Emerald Cloud", NEBULA, 2, 0x020705, 0x0D3A2A, 0x2BD67B, 0xC6FF5C),
            d("Deep Space", NEBULA, 3, 0x010208, 0x0B1440, 0x3A6BFF, 0xFFFFFF),
            d("Stardust", NEBULA, 4, 0x08060C, 0x3A2A1A, 0xFFC86B, 0xFF7AB0),

            d("Alpine Dawn", MOUNTAINS, 0, 0xFFD3A8, 0xF28C6B, 0x7A3F6B, 0x2A1838),
            d("Blue Ridge", MOUNTAINS, 1, 0xCFE8FF, 0x7FB3E0, 0x2F5D8A, 0x0F2238),
            d("Desert Mesa", MOUNTAINS, 2, 0xFFE2A0, 0xF0A050, 0xA04A2A, 0x3A1A12),
            d("Misty Peaks", MOUNTAINS, 3, 0xE8EEF0, 0xB0C2C8, 0x5E7A82, 0x1E2A2E),
            d("Volcano Dusk", MOUNTAINS, 4, 0xFF9A5A, 0xC0384A, 0x4A1430, 0x14060E),

            d("Outrun", SYNTH, 0, 0x14002A, 0xFF2BD6, 0xFFB000, 0x00E5FF),
            d("Neon Melon", SYNTH, 1, 0x03140A, 0x2BD67B, 0xFF5A6E, 0x7DFFB0),
            d("Vaporwave", SYNTH, 2, 0x1A0A3A, 0xFF8AD8, 0x7AF0FF, 0xFFE07A),
            d("Cyber Red", SYNTH, 3, 0x0C0206, 0xFF2A40, 0xFF9A3A, 0xFF4A80),
            d("Ice Grid", SYNTH, 4, 0x020A1A, 0x2FA8FF, 0xDDF6FF, 0x7AE0FF),

            d("Tropical Sea", OCEAN, 0, 0x8FE3FF, 0x18B4C8, 0x086E8A, 0xFFF3B0),
            d("Stormy Sea", OCEAN, 1, 0x5A6470, 0x34505E, 0x14262E, 0xD8E6EA),
            d("Golden Hour Sea", OCEAN, 2, 0xFFB86B, 0xD66A4A, 0x2A3A6A, 0xFFE2A0),
            d("Abyss", OCEAN, 3, 0x0A4A6A, 0x06283E, 0x010A12, 0x7AF0FF),
            d("Moonlit Sea", OCEAN, 4, 0x0C1430, 0x18305A, 0x06102A, 0xEEF2FF),

            d("Inferno", FLAMES, 0, 0x0A0000, 0xB01000, 0xFF7A00, 0xFFF0A0),
            d("Blue Flame", FLAMES, 1, 0x00020C, 0x0A2AB0, 0x2FA8FF, 0xE8FFFF),
            d("Soul Fire", FLAMES, 2, 0x000A08, 0x007A6A, 0x2BFFD0, 0xE0FFF8),
            d("Void Fire", FLAMES, 3, 0x05000C, 0x5A0AB0, 0xC05CFF, 0xFFE0FF),
            d("Melon Fire", FLAMES, 4, 0x010A04, 0x0A7A3A, 0x2BD67B, 0xEAFFB0),

            d("Magma", LAVA, 0, 0x14100E, 0xFF3A00, 0xFFB000, 0x2A2420),
            d("Obsidian Rift", LAVA, 1, 0x0A0612, 0x8A3AFF, 0xE0B0FF, 0x1A1228),
            d("Toxic Crust", LAVA, 2, 0x0E120A, 0x7AFF2B, 0xE8FFA0, 0x202818),
            d("Frozen Lava", LAVA, 3, 0x0C1418, 0x2FC9FF, 0xE8FFFF, 0x1A262E),
            d("Gold Vein", LAVA, 4, 0x16120A, 0xFFB000, 0xFFF0A0, 0x2A2416),

            d("Ice Crystal", CRYSTAL, 0, 0xBFEFFF, 0x5AC0E8, 0x1A5A8A, 0xFFFFFF),
            d("Amethyst", CRYSTAL, 1, 0xE6C8FF, 0x9A5CE0, 0x3A1A6A, 0xFFFFFF),
            d("Emerald", CRYSTAL, 2, 0xB8FFD8, 0x2BD67B, 0x0A5A30, 0xFFFFFF),
            d("Ruby", CRYSTAL, 3, 0xFFC0C8, 0xE02A4A, 0x5A0A1A, 0xFFFFFF),
            d("Topaz", CRYSTAL, 4, 0xFFE8B0, 0xF0A030, 0x6A3A0A, 0xFFFFFF),

            d("Cathedral", GLASS, 0, 0xE0303A, 0x2A5AE0, 0xF0C030, 0x2BA060),
            d("Sea Glass", GLASS, 1, 0x7AE0D0, 0x3AA8C8, 0xB8F0E0, 0x2A6A8A),
            d("Sunset Glass", GLASS, 2, 0xFF7A3A, 0xFF3A6A, 0xFFC03A, 0x8A2A6A),
            d("Night Glass", GLASS, 3, 0x2A2A8A, 0x5A3AB0, 0x1A6A9A, 0xC0A0FF),
            d("Melon Glass", GLASS, 4, 0x2BD67B, 0xFF5A6E, 0xA8F0C0, 0x0A6A3A),

            d("Carrara", MARBLE, 0, 0xF4F2EE, 0xC8C4BC, 0x6A665E, 0xD8B060),
            d("Black Gold", MARBLE, 1, 0x101012, 0x26262A, 0xE8C060, 0xFFF0B0),
            d("Malachite", MARBLE, 2, 0x0A4A30, 0x1A8A5A, 0x6AE0A8, 0x053020),
            d("Rose Quartz", MARBLE, 3, 0xFBE0E4, 0xE8A8B8, 0xA05A70, 0xFFFFFF),
            d("Lapis", MARBLE, 4, 0x10246A, 0x2A4AB0, 0xE8C060, 0x0A1440),

            d("Mainboard", CIRCUIT, 0, 0x06140C, 0x0E2A1A, 0x2BD67B, 0xE8FFB0),
            d("Hacker Blue", CIRCUIT, 1, 0x040A16, 0x0A1A30, 0x2FA8FF, 0xDDF6FF),
            d("Overclock", CIRCUIT, 2, 0x140806, 0x2A120A, 0xFF7A2A, 0xFFE0A0),
            d("Quantum", CIRCUIT, 3, 0x0C0616, 0x1C0E30, 0xC05CFF, 0xFFE0FF),
            d("Gold Trace", CIRCUIT, 4, 0x0E0E0E, 0x1C1C1C, 0xE8C060, 0xFFF0B0),

            d("Honeycomb", HEX, 0, 0x1A1004, 0xB07A10, 0xFFC03A, 0xFFF0B0),
            d("Hex Shield", HEX, 1, 0x020A16, 0x0A2A4A, 0x2FC9FF, 0xE8FFFF),
            d("Melon Hex", HEX, 2, 0x03100A, 0x0A3A20, 0x2BD67B, 0xEAFFB0),
            d("Plasma Hex", HEX, 3, 0x10020C, 0x3A0A2A, 0xFF3AA8, 0xFFD0F0),
            d("Carbon", HEX, 4, 0x0A0A0C, 0x18181C, 0x5A5A66, 0xC8C8D0),

            d("Highlands", TOPO, 0, 0x1E3A2A, 0x3A6A3A, 0xC8B070, 0xF4E8C8),
            d("Contour Night", TOPO, 1, 0x060A14, 0x0E1628, 0x2BD67B, 0x2FA8FF),
            d("Sandstone", TOPO, 2, 0xF0D8A8, 0xD8A868, 0xA86A3A, 0x5A3A1A),
            d("Glacial Map", TOPO, 3, 0xEAF6FF, 0xB8DCF0, 0x5A9AC0, 0x1A4A6A),
            d("Heatmap", TOPO, 4, 0x10082A, 0x8A1A6A, 0xFF6A2A, 0xFFE87A),

            d("Pine Moon", FOREST, 0, 0x0A1430, 0x2A3A6A, 0x08101E, 0xF4EED0),
            d("Autumn Woods", FOREST, 1, 0xFFC08A, 0xE0703A, 0x3A140A, 0xFFE8B0),
            d("Foggy Forest", FOREST, 2, 0xD8E2E0, 0x98AEA8, 0x1A2A26, 0xFFFFFF),
            d("Enchanted Wood", FOREST, 3, 0x14082A, 0x3A1A5A, 0x06030E, 0x7AFFD0),
            d("Melon Grove", FOREST, 4, 0xC8F0B0, 0x6AB06A, 0x0A2A14, 0xFFF0B0),

            d("Sakura", BLOSSOM, 0, 0xFFE8EE, 0xFFC0D0, 0x4A2A2A, 0xFF7AA0),
            d("Night Blossom", BLOSSOM, 1, 0x100A20, 0x2A1A40, 0x0A0610, 0xFF9AC8),
            d("Plum Rain", BLOSSOM, 2, 0xF0E0FF, 0xC8A8F0, 0x3A2440, 0xA05CE0),
            d("Golden Bloom", BLOSSOM, 3, 0xFFF4D8, 0xFFD890, 0x5A3A1A, 0xFFB000),
            d("Melon Bloom", BLOSSOM, 4, 0xE8FFE8, 0xB0F0C0, 0x1A3A2A, 0xFF5A6E),

            d("Dragon Green", SCALES, 0, 0x04140A, 0x0E4A2A, 0x2BD67B, 0xD8FFB0),
            d("Wyvern Red", SCALES, 1, 0x140406, 0x5A0A14, 0xFF3A3A, 0xFFD0A0),
            d("Mermaid", SCALES, 2, 0x04101A, 0x0A4A6A, 0x2FE0D0, 0xE0B0FF),
            d("Ender Scale", SCALES, 3, 0x06040E, 0x1E103A, 0x8A5CFF, 0x2BFFD0),
            d("Golden Scale", SCALES, 4, 0x140E04, 0x5A3A0A, 0xFFC03A, 0xFFF4C0),

            d("Melon Crest", CREST, 0, 0x0E5A30, 0x0A3A20, 0xE8C060, 0x2BD67B),
            d("Royal Crown", CREST, 1, 0x3A0A5A, 0x1A0630, 0xE8C060, 0xFFF0B0),
            d("Star Knight", CREST, 2, 0x0A2A6A, 0xE8E8F0, 0xE8C060, 0xFFFFFF),
            d("Crystal Order", CREST, 3, 0x101018, 0x6A1A2A, 0xC0C8D8, 0x7AE0FF),
            d("Thunder Guild", CREST, 4, 0x1A1A1A, 0xE0A010, 0xF0F0F0, 0xFFE03A),

            d("Hologram", PLASMA, 0, 0x7AE0FF, 0xFF8AD8, 0xFFF07A, 0xB0FFB0),
            d("Liquid Chrome", PLASMA, 1, 0x101418, 0x6A7480, 0xE8F0F8, 0x2A3038),
            d("Toxic Ooze", PLASMA, 2, 0x0A1A04, 0x3AA010, 0xC8FF3A, 0x062A08),
            d("Candy Swirl", PLASMA, 3, 0xFF7AB0, 0xFFE0F0, 0x7AD8FF, 0xFFF0A0),
            d("Molten Gold", PLASMA, 4, 0x3A2004, 0xB07010, 0xFFD050, 0xFFF8D0),

            d("Watermelon", MELON, 0, 0x0E5A2A, 0x2A9A4A, 0xF23A4A, 0x1A0A0A),
            d("Glistering Melon", MELON, 1, 0x7A5A0A, 0xE8B830, 0xFFE070, 0x5A3A04),
            d("Melon Patch", MELON, 2, 0x0A3A1A, 0x2BD67B, 0x7AE09A, 0x062A12),
            d("Yellow Melon", MELON, 3, 0x0E5A2A, 0x2A9A4A, 0xFFD23A, 0x2A1A0A),
            d("Melon Rind", MELON, 4, 0x0A3A1A, 0x1A7A3A, 0xA8E8A0, 0xF4FFE8),
    };

    /** The base designs, then generated ones: every new style in five colour sets, every old style in five more. */
    public static final Design[] ALL = build();

    private static Design[] build() {
        java.util.List<Design> out = new java.util.ArrayList<>(java.util.Arrays.asList(BASE));
        java.util.Set<String> names = new java.util.HashSet<>();
        for (Design b : BASE) names.add(b.name());
        String[] nouns = {"Night", "Aurora", "Nebula", "Peaks", "Synthwave", "Sea", "Flames", "Magma", "Crystal", "Glass", "Marble",
                "Circuit", "Hex", "Contours", "Woods", "Blossom", "Scales", "Crest", "Plasma", "Melon",
                "Storm", "Tiger", "Leopard", "Camo", "Plaid", "Splatter", "Glitch", "Kintsugi", "Spiral", "Rain"};
        for (int st = STORM; st <= RAIN; st++)
            for (int k = 0; k < 5; k++) {
                int pi = Math.floorMod(st * 7 + k * 6, PALS.length);
                add(out, names, PAL_NAMES[pi] + " " + nouns[st], st, k, capePal(st, PALS[pi]));
            }
        for (int st = 0; st < STORM; st++)
            for (int k = 0; k < 5; k++) {
                int pi = Math.floorMod(st * 11 + k * 7 + 3, PALS.length);
                add(out, names, PAL_NAMES[pi] + " " + nouns[st], st, k, capePal(st, PALS[pi]));
            }
        return out.toArray(new Design[0]);
    }

    private static void add(java.util.List<Design> out, java.util.Set<String> names, String name, int style, int variant, int[] pal) {
        String n = name;
        for (int i = 2; names.contains(n); i++) n = name + " " + i;
        names.add(n);
        out.add(new Design(n, style, variant, pal));
    }

    // ------------------------------------------------------------------ texture

    /** The full cape texture: 64x32 times scale, ARGB, laid out like a vanilla cape (front, inside, edges, elytra). */
    public static int[] texture(Design d, int scale) {
        int W = 64 * scale, H = 32 * scale;
        int[] out = new int[W * H];
        int lining = lining(d), edge = edge(d);
        // front (outside) 1..11 x 1..17, inside 12..22 x 1..17
        for (int y = scale; y < 17 * scale; y++) {
            double fy = (y - scale + 0.5) / (16.0 * scale);
            for (int x = scale; x < 11 * scale; x++) {
                double fx = (x - scale + 0.5) / (10.0 * scale) * 0.625;
                out[y * W + x] = 0xFF000000 | paint(d, fx, fy, 1.0 / (16.0 * scale));
            }
            for (int x = 12 * scale; x < 22 * scale; x++) {
                double fx = (x - 12 * scale + 0.5) / (10.0 * scale);
                double n = noise(fx * 9, fy * 14, 77) * 0.06 + (1 - fy) * 0.05;
                out[y * W + x] = 0xFF000000 | shade(lining, 1 + n);
            }
        }
        // edges: left 0..1, right 11..12 (y 1..17), top 1..11 and bottom 11..21 (y 0..1)
        for (int y = 0; y < 17 * scale; y++)
            for (int x = 0; x < 22 * scale; x++) {
                int i = y * W + x;
                if (out[i] != 0) continue;
                boolean side = y >= scale && (x < scale || (x >= 11 * scale && x < 12 * scale));
                boolean cap = y < scale && x >= scale && x < 21 * scale;
                if (side || cap) out[i] = 0xFF000000 | edge;
            }
        // elytra (22..46 x 0..22): the same design over the wing
        // the wing is a 10x20x2 box at (22, 0): its two big faces start at x 24 and 36, y 2
        for (int y = 0; y < 22 * scale; y++) {
            double fy = Math.max(0, Math.min(1, (y - 2 * scale + 0.5) / (20.0 * scale)));
            for (int x = 22 * scale; x < 46 * scale; x++) {
                double lx = (x - 22 * scale + 0.5) / scale; // 0..24 in texture pixels
                double u = lx < 12 ? (lx - 2) / 10 : (lx - 14) / 10;
                u = Math.max(0, Math.min(1, u));
                if (lx >= 12) u = 1 - u; // the back face is mirrored so the design lines up
                out[y * W + x] = 0xFF000000 | paint(d, u * 0.625, fy, 1.0 / (20.0 * scale));
            }
        }
        return out;
    }

    /** Just the outside of the cape, w x h pixels (for previews). */
    public static int[] face(Design d, int w, int h) {
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                out[y * w + x] = 0xFF000000 | paint(d, (x + 0.5) / w * 0.625, (y + 0.5) / h, 1.0 / h);
        return out;
    }

    static int lining(Design d) {
        int c = d.pal[0];
        if (lum(c) > 0.55) c = d.pal[2];
        return shade(c, lum(c) > 0.3 ? 0.55 : 0.9);
    }

    static int edge(Design d) {
        return shade(d.pal[lum(d.pal[0]) > 0.55 ? 2 : 1], 0.8);
    }

    /** The color of the outside at (x, y) in face space; px is the size of one pixel there (for soft edges). */
    public static int paint(Design d, double x, double y, double px) {
        int[] p = d.pal;
        int v = d.variant;
        long seed = d.name.hashCode();
        return switch (d.style) {
            case NIGHT -> night(p, v, seed, x, y, px);
            case AURORA -> aurora(p, v, seed, x, y, px);
            case NEBULA -> nebula(p, v, seed, x, y);
            case MOUNTAINS -> mountains(p, v, seed, x, y, px);
            case SYNTH -> synth(p, v, seed, x, y, px);
            case OCEAN -> ocean(p, v, seed, x, y, px);
            case FLAMES -> flames(p, v, seed, x, y);
            case LAVA -> lava(p, v, seed, x, y, px);
            case CRYSTAL -> crystal(p, v, seed, x, y, px);
            case GLASS -> glass(p, v, seed, x, y, px);
            case MARBLE -> marble(p, v, seed, x, y);
            case CIRCUIT -> circuit(p, v, seed, x, y, px);
            case HEX -> hex(p, v, seed, x, y, px);
            case TOPO -> topo(p, v, seed, x, y, px);
            case FOREST -> forest(p, v, seed, x, y, px);
            case BLOSSOM -> blossom(p, v, seed, x, y, px);
            case SCALES -> scales(p, v, seed, x, y, px);
            case CREST -> crest(p, v, seed, x, y, px);
            case PLASMA -> plasma(p, v, seed, x, y);
            case MELON -> melon(p, v, seed, x, y, px);
            case STORM -> storm(p, v, seed, x, y, px);
            case TIGER -> tiger(p, v, seed, x, y);
            case LEOPARD -> leopard(p, v, seed, x, y, px);
            case CAMO -> camo(p, v, seed, x, y);
            case PLAID -> plaid(p, v, seed, x, y);
            case SPLATTER -> splatter(p, v, seed, x, y, px);
            case GLITCH -> glitch(p, v, seed, x, y);
            case KINTSUGI -> kintsugi(p, v, seed, x, y, px);
            case SPIRAL -> spiral(p, v, seed, x, y);
            default -> rain(p, v, seed, x, y, px);
        };
    }

    // ------------------------------------------------------------------ styles

    private static int stars(int c, long seed, double x, double y, double density, double px) {
        double s = 70;
        double gx = x * s, gy = y * s;
        int ix = (int) Math.floor(gx), iy = (int) Math.floor(gy);
        for (int oy = -1; oy <= 1; oy++)
            for (int ox = -1; ox <= 1; ox++) {
                int cx = ix + ox, cy = iy + oy;
                double h = hash(cx, cy, seed);
                if (h > density) continue;
                double sx = cx + hash(cx, cy, seed + 1), sy = cy + hash(cx, cy, seed + 2);
                double r = 0.05 + 0.18 * hash(cx, cy, seed + 3) * hash(cx, cy, seed + 4);
                double dd = Math.hypot(gx - sx, gy - sy);
                double core = smooth(r + px * s, r - px * s, dd);
                double halo = Math.exp(-dd * dd / (r * r * 9)) * 0.35;
                double cross = r > 0.13 ? Math.max(0, 1 - Math.abs(gx - sx) * 14) * Math.max(0, 1 - Math.abs(gy - sy) / 0.9)
                        + Math.max(0, 1 - Math.abs(gy - sy) * 14) * Math.max(0, 1 - Math.abs(gx - sx) / 0.9) : 0;
                c = screen(c, 0xFFFFFF, Math.min(1, core + halo + cross * 0.5));
            }
        return c;
    }

    private static int night(int[] p, int v, long seed, double x, double y, double px) {
        int c = grad(y * y, p[2], p[1], p[0]);
        c = grad(1 - y, c, c, c);
        c = mix(p[0], p[1], Math.pow(y, 1.2));
        c = mix(c, p[2], smooth(0.55, 1.0, y) * 0.8);
        double haze = fbm(x * 3, y * 5, seed, 4);
        c = screen(c, p[2], haze * 0.25 * y);
        c = stars(c, seed, x, y, 0.13 * (1.1 - y), px);
        // moon
        double mx = 0.42, my = 0.22, r = 0.11;
        if (v == 2) r = 0.14;
        double dm = Math.hypot(x - mx, y - my);
        double cut = Math.hypot(x - mx + r * 0.45, y - my - r * 0.25);
        double disc = smooth(r + px, r - px, dm);
        double crescent = v == 0 || v == 4 ? disc * smooth(r * 0.85 - px, r * 0.85 + px, cut) : disc;
        int moon = shade(p[3], 0.92 + 0.12 * fbm(x * 30, y * 30, seed + 9, 3));
        c = screen(c, p[3], Math.exp(-Math.max(0, dm - r) * 18) * 0.35);
        c = mix(c, moon, crescent);
        // hills
        double hill = 0.86 + 0.05 * Math.sin(x * 9 + seed % 7) + 0.03 * fbm(x * 6, 0, seed + 3, 3);
        c = mix(c, shade(p[0], 0.6), smooth(hill - px, hill + px, y));
        if (v == 3) c = mix(c, 0xE8F4FF, smooth(hill - px, hill + px, y) * (0.25 + 0.2 * fbm(x * 20, y * 20, seed, 2)));
        return c;
    }

    private static int aurora(int[] p, int v, long seed, double x, double y, double px) {
        int c = mix(p[0], p[1], y);
        c = stars(c, seed, x, y, 0.09, px);
        for (int band = 0; band < 3; band++) {
            double off = band * 0.17;
            double wave = 0.28 + off + 0.08 * Math.sin(x * 11 + band * 2 + seed % 5) + 0.06 * fbm(x * 4, band, seed + band, 3);
            double dy = wave - y;
            if (dy < 0) {
                double fall = Math.exp(dy * 30);
                double rays = 0.6 + 0.4 * Math.sin(x * 140 + fbm(x * 10, band, seed, 2) * 20);
                int col = mix(p[2], p[3], band / 2.0 + 0.2 * Math.sin(x * 6));
                c = screen(c, col, fall * rays * 0.7);
            } else {
                double up = Math.exp(-dy * 9) * (0.6 + 0.4 * Math.sin(x * 140 + fbm(x * 10, band, seed, 2) * 20));
                int col = mix(p[3], p[2], band / 2.0);
                c = screen(c, col, up * 0.55);
            }
        }
        // snowy hills and reflection
        double hill = 0.84 + 0.04 * Math.sin(x * 7 + 1) + 0.03 * fbm(x * 5, 3, seed, 3);
        double t = smooth(hill - px, hill + px, y);
        int ground = mix(shade(p[1], 0.5), mix(p[2], 0xFFFFFF, 0.6), 0.25 * (1 - (y - hill) * 6));
        c = mix(c, shade(ground, 0.7 + 0.3 * fbm(x * 25, y * 25, seed + 5, 2)), t);
        return c;
    }

    private static int nebula(int[] p, int v, long seed, double x, double y) {
        double wx = x * 2.2 + 1.5 * fbm(x * 2, y * 2, seed, 5);
        double wy = y * 2.2 + 1.5 * fbm(x * 2 + 5, y * 2 + 3, seed, 5);
        double n = fbm(wx, wy, seed + 7, 6);
        double m = fbm(wx * 2, wy * 2, seed + 11, 4);
        int c = mix(p[0], p[1], smooth(0.3, 0.65, n));
        c = screen(c, p[2], smooth(0.48, 0.72, n));
        c = screen(c, p[3], smooth(0.5, 0.8, m) * smooth(0.45, 0.7, n) * 0.85);
        double dust = smooth(0.62, 0.42, fbm(x * 6, y * 6, seed + 13, 4));
        c = shade(c, 1 - dust * 0.45);
        if (v == 3 || v == 0) { // a glowing core
            double dc = Math.hypot(x - 0.31, y - 0.45);
            c = screen(c, p[3], Math.exp(-dc * dc * 60) * 0.8);
        }
        return stars(c, seed, x, y, 0.12, 0.002);
    }

    private static int mountains(int[] p, int v, long seed, double x, double y, double px) {
        int c = grad(y / 0.75, p[0], p[1], mix(p[1], p[2], 0.5));
        double sx = 0.31, sy = 0.36, sr = 0.13;
        double ds = Math.hypot(x - sx, y - sy);
        int sun = mix(0xFFFFFF, p[0], 0.3);
        c = screen(c, p[0], Math.exp(-ds * 8) * 0.6);
        c = mix(c, sun, smooth(sr + px, sr - px, ds));
        if (v == 2 || v == 4) for (int i = 0; i < 3; i++) { // clouds
            double cy = 0.15 + i * 0.1;
            double cl = fbm(x * 4 + i * 3, (y - cy) * 18, seed + i, 4);
            c = mix(c, mix(p[0], 0xFFFFFF, 0.4), smooth(0.58, 0.68, cl) * 0.6 * Math.exp(-Math.pow((y - cy) * 14, 2)));
        }
        for (int layer = 0; layer < 4; layer++) {
            double base = 0.5 + layer * 0.12;
            double amp = 0.16 - layer * 0.025;
            double ridge = base - amp * Math.abs(fbm(x * (2.5 + layer), layer * 3.1, seed + layer * 17, 5) * 2 - 1) * 2
                    - amp * 0.4 * Math.sin(x * (5 + layer) + layer);
            if (v == 2) ridge = base - amp * 0.9 * (smooth(0.45, 0.55, fbm(x * 3, layer, seed + layer, 2)) );
            double t = smooth(ridge - px, ridge + px, y);
            int col = mix(p[2], p[3], layer / 3.0);
            double light = 0.08 * (fbm(x * 30, y * 30, seed + layer, 3) - 0.5);
            int land = shade(col, 1 + light - (y - ridge) * 0.6);
            if (v == 3) land = mix(land, p[0], Math.exp(-(y - ridge) * 18) * 0.5);
            c = mix(c, land, t);
        }
        return c;
    }

    private static int synth(int[] p, int v, long seed, double x, double y, double px) {
        double horizon = 0.56;
        int c;
        if (y < horizon) {
            c = grad(y / horizon, p[0], mix(p[0], p[1], 0.5), p[1]);
            c = stars(c, seed, x, y, 0.15 * (1 - y / horizon), px);
            double sx = 0.3125, sy = 0.4, sr = 0.17;
            double ds = Math.hypot(x - sx, y - sy);
            double bands = y > sy ? Math.sin((y - sy) * 160) * 0.5 + 0.5 : 1;
            double cutw = (y - sy) / sr;
            boolean gap = y > sy && bands < 0.25 + cutw * 0.6;
            int sun = grad((y - (sy - sr)) / (2 * sr), p[2], mix(p[2], p[1], 0.5), p[1]);
            c = screen(c, p[2], Math.exp(-ds * 7) * 0.45);
            if (!gap) c = mix(c, sun, smooth(sr + px, sr - px, ds));
            double ridge = horizon - 0.06 * Math.abs(fbm(x * 5, 1, seed, 4) * 2 - 1) - 0.02;
            c = mix(c, shade(p[0], 0.7), smooth(ridge - px, ridge + px, y));
            double edgeLine = Math.exp(-Math.abs(y - ridge) / (px * 2)) * 0.6;
            c = screen(c, p[3], edgeLine);
        } else {
            double dz = (y - horizon);
            double inv = 1 / Math.max(dz, 0.004);
            double gx = (x - 0.3125) * inv * 1.6, gz = inv * 0.35;
            double lwx = px * inv * 1.6 * 1.2, lwz = px * inv * inv * 0.35 * 1.2;
            double lx = Math.abs(gx - Math.round(gx)), lz = Math.abs(gz - Math.round(gz));
            double line = Math.max(smooth(lwx + 0.02, lwx * 0.3, lx), smooth(lwz + 0.02, lwz * 0.3, lz));
            line *= Math.min(1, dz * 25);
            c = mix(shade(p[0], 0.6), p[0], dz * 2);
            c = screen(c, p[3], line + Math.exp(-dz * 40) * 0.5);
        }
        return c;
    }

    private static int ocean(int[] p, int v, long seed, double x, double y, double px) {
        if (v == 3) { // the deep sea: light rays and bubbles
            int c = grad(y, p[0], p[1], p[2]);
            for (int i = 0; i < 5; i++) {
                double rx = 0.1 + i * 0.12 + y * 0.15;
                double ray = Math.exp(-Math.pow((x - rx) * 30, 2)) * (1 - y);
                c = screen(c, p[3], ray * 0.25);
            }
            double bx = x * 18, by = y * 18 + fbm(x * 3, 0, seed, 2) * 4;
            int ix = (int) Math.floor(bx), iy = (int) Math.floor(by);
            double h = hash(ix, iy, seed);
            if (h < 0.18) {
                double cx = ix + 0.5, cy = iy + 0.5, r = 0.15 + 0.25 * hash(ix, iy, seed + 1);
                double dd = Math.hypot(bx - cx, by - cy);
                double ring = Math.exp(-Math.pow((dd - r) / 0.05, 2));
                c = screen(c, p[3], ring * 0.6 + smooth(r, 0, dd) * 0.08);
                c = screen(c, 0xFFFFFF, Math.exp(-Math.pow(Math.hypot(bx - cx + r * 0.4, by - cy + r * 0.4) / 0.06, 2)) * 0.7);
            }
            return c;
        }
        double horizon = 0.38;
        if (y < horizon) {
            int c = mix(p[0], mix(p[0], p[3], 0.5), y / horizon);
            if (v == 4) c = stars(c, seed, x, y, 0.2, px);
            double sx = 0.3125, sy = 0.27;
            double ds = Math.hypot(x - sx, y - sy);
            c = screen(c, p[3], Math.exp(-ds * 9) * 0.5);
            c = mix(c, mix(p[3], 0xFFFFFF, 0.4), smooth(0.07 + px, 0.07 - px, ds));
            if (v == 1) {
                double cl = fbm(x * 3, y * 6, seed, 5);
                c = mix(c, shade(p[0], 0.75), smooth(0.4, 0.7, cl));
            }
            return c;
        }
        double dz = y - horizon;
        double inv = 1 / Math.max(dz, 0.01);
        double wave = fbm((x - 0.3125) * inv * 1.2, inv * 2.2, seed, 4);
        int c = grad(dz / (1 - horizon), p[1], mix(p[1], p[2], 0.6), p[2]);
        double crest = smooth(0.6, 0.75, wave);
        c = mix(c, shade(p[1], 1.3), crest * 0.5);
        double glint = Math.exp(-Math.pow((x - 0.3125) * (8 - dz * 6), 2)) * smooth(0.5, 0.7, wave);
        c = screen(c, p[3], glint * 0.8);
        c = mix(c, 0xFFFFFF, smooth(0.72, 0.8, wave) * 0.35 * (1 - dz));
        return c;
    }

    private static int flames(int[] p, int v, long seed, double x, double y) {
        double t = 1 - y;
        double wx = x * 7 + 0.8 * fbm(x * 3, y * 3, seed + 3, 3);
        double n = fbm(wx, y * 3 + 0.8 * fbm(x * 4, y * 2, seed, 3), seed, 6);
        double tongues = 0.5 + 0.5 * Math.sin(wx * 2.2 + n * 5);
        double heat = (y * 1.35 - 0.3) + (n - 0.5) * 1.2 + (tongues - 0.5) * 0.35 * (1 - y);
        heat = Math.max(0, Math.min(1, heat));
        int c = grad(heat, p[0], p[1], p[2], p[3]);
        return glints(c, p[3], seed + 9, x, y, 50, 0.05 * t, 0.12);
    }

    private static int lava(int[] p, int v, long seed, double x, double y, double px) {
        double wx = x + 0.04 * fbm(x * 8, y * 8, seed, 3), wy = y + 0.04 * fbm(x * 8 + 4, y * 8, seed, 3);
        double[] vo = voronoi(wx * 7, wy * 7, seed);
        double crack = vo[1] - vo[0];
        double w = 0.12 + 0.12 * fbm(x * 5, y * 5, seed + 5, 3);
        double glow = smooth(w, 0, crack);
        int rock = shade(mix(p[0], p[3], hash((int) vo[2], (int) vo[3], seed)), 0.8 + 0.4 * fbm(x * 40, y * 40, seed + 1, 3));
        rock = shade(rock, 0.75 + crack * 0.5);
        int c = mix(rock, p[1], smooth(w * 2.2, w, crack) * 0.6);
        c = mix(c, grad(glow, p[1], p[2], mix(p[2], 0xFFFFFF, 0.5)), glow);
        return c;
    }

    private static int crystal(int[] p, int v, long seed, double x, double y, double px) {
        double[] vo = voronoi(x * 6 + y * 1.5, y * 4.5, seed);
        double cellH = hash((int) vo[2], (int) vo[3], seed);
        double ang = cellH * Math.PI * 2;
        double facet = 0.5 + 0.5 * Math.sin((x * Math.cos(ang) + y * Math.sin(ang)) * 9 + cellH * 6);
        int c = grad(facet * 0.8 + y * 0.2, p[0], p[1], p[2]);
        double edge = vo[1] - vo[0];
        c = mix(c, p[3], smooth(0.06, 0.0, edge) * 0.8);
        c = screen(c, p[3], smooth(0.9, 1.0, facet) * 0.5);
        return glints(c, 0xFFFFFF, seed + 3, x, y, 30, 0.05, 0.3);
    }

    /** Soft little four pointed sparkles. */
    private static int glints(int c, int col, long seed, double x, double y, double s, double density, double size) {
        double gx = x * s, gy = y * s;
        int ix = (int) Math.floor(gx), iy = (int) Math.floor(gy);
        if (hash(ix, iy, seed) > density) return c;
        double cx = ix + 0.2 + 0.6 * hash(ix, iy, seed + 1), cy = iy + 0.2 + 0.6 * hash(ix, iy, seed + 2);
        double dx = Math.abs(gx - cx), dy = Math.abs(gy - cy);
        double r = size * (0.5 + hash(ix, iy, seed + 3));
        double star = Math.exp(-(dx * dx + dy * dy) / (r * r * 0.15))
                + Math.max(0, 1 - dx / r) * Math.exp(-dy * dy / (r * r * 0.004)) + Math.max(0, 1 - dy / r) * Math.exp(-dx * dx / (r * r * 0.004));
        return screen(c, col, Math.min(1, star));
    }

    private static int glass(int[] p, int v, long seed, double x, double y, double px) {
        double[] vo = voronoi(x * 6, y * 7, seed);
        double h = hash((int) vo[2], (int) vo[3], seed);
        int col = p[(int) (h * 4) % 4];
        double light = 0.75 + 0.35 * (1 - y) + 0.15 * fbm(x * 12, y * 12, seed + 2, 3);
        double inner = smooth(0.0, 0.35, vo[1] - vo[0]);
        int c = shade(col, light * (0.8 + 0.25 * inner));
        c = screen(c, 0xFFFFFF, Math.exp(-Math.pow((x - 0.3125) * 4, 2) - Math.pow((y - 0.3) * 3, 2)) * 0.25);
        double lead = smooth(0.07, 0.04, vo[1] - vo[0]);
        c = mix(c, 0x14110E, lead);
        double frame = Math.min(Math.min(x, 0.625 - x), Math.min(y, 1 - y));
        c = mix(c, 0x14110E, smooth(0.025, 0.02, frame));
        return c;
    }

    private static int marble(int[] p, int v, long seed, double x, double y) {
        double wx = x * 2 + 1.2 * fbm(x * 3, y * 3, seed, 6);
        double wy = y * 2 + 1.2 * fbm(x * 3 + 7, y * 3 + 2, seed, 6);
        double vein = Math.abs(Math.sin((wx + wy * 0.6) * 6));
        double fine = Math.abs(Math.sin((wx * 1.7 - wy) * 14 + fbm(x * 9, y * 9, seed + 3, 4) * 5));
        int c = mix(p[0], p[1], fbm(wx, wy, seed + 5, 4));
        c = mix(c, p[2], smooth(0.12, 0.0, vein) * 0.8);
        c = mix(c, p[3], smooth(0.05, 0.0, fine) * 0.5);
        return c;
    }

    private static int circuit(int[] p, int v, long seed, double x, double y, double px) {
        double s = 18;
        double gx = x * s, gy = y * s;
        int ix = (int) Math.floor(gx), iy = (int) Math.floor(gy);
        double fx = gx - ix, fy = gy - iy;
        int c = mix(p[0], p[1], fbm(x * 4, y * 4, seed, 3));
        double h = hash(ix, iy, seed);
        double line = 0, lw = 0.09;
        boolean right = hash(ix, iy, seed + 1) < 0.36, down = hash(ix, iy, seed + 2) < 0.36;
        boolean fromLeft = hash(ix - 1, iy, seed + 1) < 0.36, fromUp = hash(ix, iy - 1, seed + 2) < 0.36;
        if (right) line = Math.max(line, fx > 0.5 ? smooth(lw, lw * 0.5, Math.abs(fy - 0.5)) : 0);
        if (fromLeft) line = Math.max(line, fx < 0.5 ? smooth(lw, lw * 0.5, Math.abs(fy - 0.5)) : 0);
        if (down) line = Math.max(line, fy > 0.5 ? smooth(lw, lw * 0.5, Math.abs(fx - 0.5)) : 0);
        if (fromUp) line = Math.max(line, fy < 0.5 ? smooth(lw, lw * 0.5, Math.abs(fx - 0.5)) : 0);
        int links = (right ? 1 : 0) + (fromLeft ? 1 : 0) + (down ? 1 : 0) + (fromUp ? 1 : 0);
        double dc = Math.hypot(fx - 0.5, fy - 0.5);
        double pad = links == 1 || h < 0.08 ? smooth(0.24, 0.2, dc) * smooth(0.08, 0.12, dc) + smooth(0.08, 0.04, dc) : (links > 0 ? smooth(lw * 1.2, lw * 0.6, dc) : 0);
        double pulse = 0.55 + 0.45 * Math.sin((x + y) * 18 + h * 6);
        c = mix(c, shade(p[2], 0.5 + 0.5 * pulse), Math.max(line, pad));
        c = screen(c, p[3], Math.max(line, pad) * pulse * 0.35);
        // a chip
        double cx = 0.3125, cy = 0.5;
        if (Math.abs(x - cx) < 0.12 && Math.abs(y - cy) < 0.08) {
            c = mix(0x0A0A0C, 0x1C1C22, fbm(x * 40, y * 40, seed, 2));
            if (Math.abs(x - cx) > 0.11 || Math.abs(y - cy) > 0.07) c = p[2];
            double logo = Math.hypot(x - cx, y - cy);
            c = mix(c, p[3], smooth(0.03, 0.025, logo) * 0.8);
        } else if (Math.abs(x - cx) < 0.14 && Math.abs(y - cy) < 0.1) {
            double pinx = Math.abs(Math.sin((x - cx) * 160)), piny = Math.abs(Math.sin((y - cy) * 160));
            boolean sideX = Math.abs(x - cx) >= 0.12, sideY = Math.abs(y - cy) >= 0.08;
            if ((sideX && !sideY && piny > 0.5) || (sideY && !sideX && pinx > 0.5)) c = p[2];
        }
        return c;
    }

    private static int hex(int[] p, int v, long seed, double x, double y, double px) {
        double s = 10;
        double qx = x * s, qy = y * s;
        double[] h = hexCell(qx, qy);
        double edge = h[2];
        double cellH = hash((int) Math.round(h[0] * 10), (int) Math.round(h[1] * 10), seed);
        double wave = 0.5 + 0.5 * Math.sin(h[0] * 0.9 + h[1] * 0.7 + cellH * 3);
        int c = grad(wave * 0.7 + cellH * 0.3, p[0], p[1], mix(p[1], p[2], 0.5));
        if (v == 0) c = mix(c, p[2], smooth(0.3, 0.0, Math.abs(cellH - 0.5)) * 0.5); // honey
        double rim = smooth(0.12, 0.04, edge);
        c = mix(c, shade(p[0], 0.5), smooth(0.06, 0.0, edge));
        c = screen(c, p[2], rim * (0.3 + 0.7 * wave) * 0.8);
        c = screen(c, p[3], Math.exp(-Math.pow(Math.hypot(x - 0.3125, y - 0.45) * 3, 2)) * 0.25);
        return c;
    }

    private static int topo(int[] p, int v, long seed, double x, double y, double px) {
        double n = fbm(x * 2.5, y * 2.5, seed, 3);
        int c = grad(n, p[0], p[1], p[2], p[3]);
        double levels = 12;
        double f = n * levels;
        double dist = Math.abs(f - Math.round(f));
        double grad = Math.hypot(fbm(x * 2.5 + 0.001, y * 2.5, seed, 3) - n, fbm(x * 2.5, y * 2.5 + 0.001, seed, 3) - n) / 0.001 * levels * px;
        double lineW = Math.max(grad * 1.2, 0.02);
        double major = Math.round(f) % 4 == 0 ? 1.8 : 1;
        int ink = v == 1 ? p[2] : shade(p[0], 0.55);
        if (v == 1) c = mix(p[0], p[1], n);
        c = mix(c, ink, smooth(lineW * major, lineW * major * 0.4, dist) * 0.85);
        if (v == 1 && Math.round(f) % 4 == 0) c = screen(c, p[3], smooth(lineW * 3, 0, dist) * 0.5);
        return c;
    }

    private static int tree(double x, double y, double cx, double base, double hgt, double wid) {
        if (y > base || y < base - hgt) return 0;
        double t = (base - y) / hgt; // 0 at the base, 1 at the top
        double tiers = 4;
        double tier = (t * tiers) % 1;
        double halfW = wid * (1 - t) * (0.55 + 0.45 * (1 - tier));
        if (Math.abs(x - cx) < halfW) return 1;
        if (t < 0.12 && Math.abs(x - cx) < wid * 0.06) return 1;
        return 0;
    }

    private static int forest(int[] p, int v, long seed, double x, double y, double px) {
        int c = mix(p[0], p[1], y);
        if (v == 0 || v == 3) c = stars(c, seed, x, y, 0.2, px);
        double mx = 0.2, my = 0.2;
        double dm = Math.hypot(x - mx, y - my);
        c = screen(c, p[3], Math.exp(-dm * 10) * 0.5);
        c = mix(c, p[3], smooth(0.07 + px, 0.07 - px, dm));
        for (int layer = 0; layer < 4; layer++) {
            double base = 0.62 + layer * 0.12;
            double fog = 1 - layer / 4.0;
            int col = mix(p[2], mix(p[1], p[0], 0.3), fog * 0.85);
            double ground = base + 0.02 * Math.sin(x * 8 + layer);
            boolean in = y > ground;
            double step = 0.11 - layer * 0.012;
            int i0 = (int) Math.floor(x / step);
            for (int k = i0 - 2; k <= i0 + 2 && !in; k++) {
                double hh = hash(k, layer, seed);
                if (hash(k, layer, seed + 5) < 0.25) continue; // gaps between trees
                double cx = (k + 0.5 + (hh - 0.5) * 0.6) * step;
                double ht = 0.16 + 0.1 * hh + layer * 0.03;
                if (tree(x, y, cx, ground + 0.01, ht, step * 0.8) > 0) in = true;
            }
            if (in) c = col;
            if (v == 3 && !in) c = screen(c, p[3], Math.exp(-Math.abs(y - ground) * 30) * 0.15 * fog);
        }
        if (v == 3) { // fireflies
            double fx = x * 40, fy = y * 40;
            int ix = (int) fx, iy = (int) fy;
            if (hash(ix, iy, seed + 4) < 0.04 && y > 0.45) {
                double dd = Math.hypot(fx - ix - 0.5, fy - iy - 0.5);
                c = screen(c, p[3], Math.exp(-dd * dd * 20));
            }
        }
        return c;
    }

    private static int blossom(int[] p, int v, long seed, double x, double y, double px) {
        int c = mix(p[0], p[1], y);
        // the branch: a bent line from the top left with two twigs
        double bx = 0.02 + y * 0.35 + 0.05 * Math.sin(y * 7);
        double dist = Math.abs(x - bx);
        double branchW = 0.022 * (1 - y * 0.7);
        boolean onBranch = y < 0.85 && dist < branchW;
        for (int t = 0; t < 3; t++) {
            double ty = 0.2 + t * 0.22, len = 0.25;
            double tx0 = 0.02 + ty * 0.35 + 0.05 * Math.sin(ty * 7);
            double tt = (x - tx0) / len;
            if (tt > 0 && tt < 1) {
                double yy = ty - tt * 0.12 + 0.03 * Math.sin(tt * 6);
                if (Math.abs(y - yy) < 0.01 * (1 - tt) + px) onBranch = true;
            }
        }
        if (onBranch) c = shade(p[2], 0.9 + 0.2 * fbm(x * 80, y * 80, seed, 2));
        // flowers along the branch and twigs
        for (int i = 0; i < 26; i++) {
            double fy = 0.06 + hash(i, 1, seed) * 0.75;
            double tw = hash(i, 2, seed);
            double fx = 0.02 + fy * 0.35 + 0.05 * Math.sin(fy * 7) + tw * 0.25;
            double r = 0.025 + 0.02 * hash(i, 3, seed);
            double dx = x - fx, dy = y - fy;
            double dd = Math.hypot(dx, dy);
            if (dd > r * 1.3) continue;
            double a = Math.atan2(dy, dx) + hash(i, 4, seed) * 6;
            double petal = r * (0.65 + 0.35 * Math.abs(Math.cos(a * 2.5)));
            if (dd < petal) {
                c = mix(shade(p[3], 1.15), p[3], dd / petal);
                if (dd < r * 0.25) c = mix(c, 0xFFF0A0, 0.8);
            }
        }
        // falling petals
        double gx = x * 20, gy = y * 20 + x * 3;
        int ix = (int) Math.floor(gx), iy = (int) Math.floor(gy);
        if (hash(ix, iy, seed + 7) < 0.1) {
            double cx = ix + 0.5, cy = iy + 0.5;
            double ex = (gx - cx) * 3.5, ey = (gy - cy) * 6;
            if (ex * ex + ey * ey < 0.5) c = mix(c, p[3], 0.85);
        }
        return c;
    }

    private static int scales(int[] p, int v, long seed, double x, double y, double px) {
        double s = 9;
        double gx = x * s, gy = y * s * 2; // rows half a scale apart
        int row0 = (int) Math.floor(gy);
        double R = 0.62;
        // the row above covers the one below, so the first (highest) circle that holds the point wins
        for (int r = row0 - 1; r <= row0 + 1; r++) {
            double off = Math.floorMod(r, 2) * 0.5;
            double ccx = Math.floor(gx - off + 0.5) + off;
            double dx = gx - ccx, dy = (gy - r) * 0.5;
            double dd = Math.hypot(dx, dy);
            if (dd > R || dy < -0.05) continue;
            double sheen = 0.5 + 0.5 * Math.sin(x * 7 + y * 3 + (v == 2 || v == 3 ? fbm(x * 3, y * 3, seed, 2) * 6 : 0));
            int base = grad(sheen, p[1], p[2], p[3]);
            double t = dd / R;
            int c = shade(base, 0.45 + 0.75 * t * t + 0.1 * (dy * 2));
            c = mix(c, shade(p[0], 0.7), smooth(0.86, 0.97, t));
            c = screen(c, p[3], Math.exp(-Math.pow((t - 0.78) * 9, 2)) * 0.45 * (dy > 0.1 ? 1 : 0.3));
            return c;
        }
        return p[0];
    }

    private static int crest(int[] p, int v, long seed, double x, double y, double px) {
        double cx = 0.3125;
        int c;
        switch (v) {
            case 1 -> c = Math.abs(x - cx) < 0.06 ? p[1] : p[0]; // a center stripe
            case 2 -> c = (y > 0.15 + Math.abs(x - cx) * 1.2 && y < 0.3 + Math.abs(x - cx) * 1.2) ? p[1] : p[0]; // chevron
            case 3 -> c = (Math.abs((x - cx) - (y - 0.5) * 0.625) < 0.05 || Math.abs((x - cx) + (y - 0.5) * 0.625) < 0.05) ? p[1] : p[0];
            case 4 -> c = ((int) Math.floor((x + y * 0.5) * 8) % 2 == 0) ? p[0] : shade(p[0], 1.25);
            default -> c = x < cx ? p[0] : p[1];
        }
        c = shade(c, 0.9 + 0.15 * fbm(x * 30, y * 30, seed, 3) + 0.1 * (1 - y));
        // gold border
        double frame = Math.min(Math.min(x, 0.625 - x), Math.min(y, 1 - y));
        double border = smooth(0.04, 0.035, frame) - smooth(0.022, 0.017, frame);
        int gold = shade(p[2], 0.85 + 0.3 * Math.sin((x + y) * 40));
        c = mix(c, gold, Math.max(0, border));
        // the bottom point (banner cut)
        double hem = 0.94 + Math.abs(x - cx) * 0.1;
        c = mix(c, shade(c, 0.6), smooth(hem - 0.005, hem + 0.005, y));
        // emblem
        double ex = x - cx, ey = y - 0.48;
        double e = switch (v) {
            case 0 -> melonSdf(ex, ey);
            case 1 -> crownSdf(ex, ey);
            case 2 -> starSdf(ex, ey + 0.01, 0.15, 0.06, 5);
            case 3 -> diamondSdf(ex, ey);
            default -> boltSdf(ex, ey);
        };
        c = mix(c, shade(0x000000, 1), smooth(0.012, 0.0, e - 0.01) * 0.35);
        int emb = mix(p[3], 0xFFFFFF, 0.2 * (1 - (ey + 0.15) * 3));
        if (v == 0 && Math.sin(ex * 70) > 0.3 && Math.hypot(ex / 1.1, ey) < 0.12) emb = shade(emb, 0.7);
        c = mix(c, shade(emb, 0.85 + 0.25 * (0.5 - ey)), smooth(px, -px, e));
        c = mix(c, shade(p[2], 0.6), smooth(px * 2, 0, Math.abs(e)) * 0.7);
        return c;
    }

    private static int plasma(int[] p, int v, long seed, double x, double y) {
        double a = Math.sin(x * 9 + fbm(x * 2, y * 2, seed, 3) * 4)
                + Math.sin(y * 7 + x * 3)
                + Math.sin(Math.hypot(x - 0.3, y - 0.4) * 18 - fbm(x * 3, y * 3, seed + 1, 3) * 3);
        double t = (a + 3) / 6;
        if (v == 1 || v == 4) { // chrome and gold: hard reflections
            t = 0.5 + 0.5 * Math.sin(t * 9);
            int c = grad(t, p[0], p[1], p[2], p[1]);
            return mix(c, p[3], smooth(0.92, 1, t) * 0.6);
        }
        if (v == 2) { // ooze: blobs
            double b = smooth(0.48, 0.52, t);
            int c = mix(p[3], grad(t, p[0], p[1], p[2]), b);
            return screen(c, p[2], smooth(0.52, 0.6, t) * smooth(0.7, 0.6, t) * 0.6);
        }
        int c = grad((t * 2) % 1, p[0], p[1], p[2], p[3], p[0]);
        return mix(c, 0xFFFFFF, 0.15 * Math.sin(y * 30 + x * 10) * Math.sin(y * 30 + x * 10));
    }

    private static int melon(int[] p, int v, long seed, double x, double y, double px) {
        if (v == 4) { // a slice seen from the side: rings around a point below the hem
            double r = Math.hypot((x - 0.3125) * 1.2, y - 1.55);
            int c;
            if (r > 1.45) c = stars(mix(0x0A1A10, 0x14301E, y), seed, x, y, 0.1, px);
            else if (r > 1.41) c = mix(p[0], p[1], (1.45 - r) / 0.04);
            else if (r > 1.37) c = mix(p[2], p[3], (1.41 - r) / 0.04);
            else {
                c = shade(0xF23A4A, 0.85 + 0.25 * fbm(x * 50, y * 20, seed, 3) + (1.37 - r) * 0.3);
                double ang = Math.atan2(x - 0.3125, 1.55 - y);
                for (double ring : new double[]{1.22, 1.04, 0.86}) {
                    double spacing = 0.07;
                    long k = Math.round(ang * ring / spacing);
                    double along = (ang * ring - k * spacing), across = r - ring;
                    double e = along * along / (0.013 * 0.013) + across * across / (0.024 * 0.024);
                    if (hash(k, (long) (ring * 100), seed) < 0.7 && e < 1) c = mix(0x2A140E, 0x120606, e);
                }
            }
            return c;
        }
        if (v == 2) { // the outside of the melon: stripes
            double stripe = Math.sin((x + 0.05 * fbm(x * 4, y * 3, seed, 3)) * 26 + Math.sin(y * 6) * 0.8);
            int c = mix(p[0], p[1], smooth(-0.2, 0.2, stripe));
            c = shade(c, 0.85 + 0.3 * fbm(x * 30, y * 30, seed + 1, 3));
            double spot = Math.exp(-Math.pow(Math.hypot(x - 0.2, y - 0.25) * 5, 2));
            return screen(c, 0xFFFFFF, spot * 0.2);
        }
        // a slice: rind on top, then the flesh with seeds
        double rindEnd = 0.09, whiteEnd = 0.13;
        int c;
        if (y < rindEnd) c = mix(p[0], p[1], y / rindEnd);
        else if (y < whiteEnd) c = mix(0xE8F8D8, p[2], (y - rindEnd) / (whiteEnd - rindEnd));
        else {
            double grain = fbm(x * 50, y * 20, seed, 3);
            c = shade(p[2], 0.85 + 0.25 * grain - (y - whiteEnd) * 0.15);
            double s = 9;
            double gx = x * s, gy = y * s;
            int ix = (int) Math.floor(gx), iy = (int) Math.floor(gy);
            if (hash(ix, iy, seed) < 0.55 && iy / s > 0.18 && (ix + 1) / s < 0.625) {
                double cx = ix + 0.35 + 0.3 * hash(ix, iy, seed + 1), cy = iy + 0.36 + 0.28 * hash(ix, iy, seed + 2);
                double ex = (gx - cx) * 5, ey = (gy - cy) * 3.2;
                double dd = ex * ex + ey * ey;
                if (dd < 1) c = mix(p[3], shade(p[3], 2.5), Math.max(0, -ex - ey) * 0.3);
            }
        }
        if (v == 1) { // glistering: gold dust and sparkles
            c = screen(c, 0xFFF0A0, smooth(0.6, 0.9, fbm(x * 20, y * 20, seed + 4, 3)) * 0.5);
            double sp = hash((int) (x * 160), (int) (y * 160), seed + 6);
            if (sp < 0.01) c = 0xFFFFFF;
        }
        return c;
    }

    private static int storm(int[] p, int v, long seed, double x, double y, double px) {
        double cl = fbm(x * 3, y * 4, seed, 6);
        int c = mix(p[0], p[1], smooth(0.3, 0.75, cl) * (1 - y * 0.4));
        c = mix(c, shade(p[1], 1.4), smooth(0.6, 0.8, cl) * 0.5);
        // a bolt: a jagged line from the top down, with a branch
        double bx = 0.3 + 0.12 * (fbm(y * 6, 1, seed, 4) - 0.5) * 3;
        double w = 0.006 + 0.004 * (1 - y);
        double bolt = smooth(w * 3, 0, Math.abs(x - bx)) * smooth(0.95, 0.75, y);
        double br = 0.3 + (y - 0.35) * 0.5 + 0.1 * (fbm(y * 7, 4, seed, 3) - 0.5) * 3;
        double branch = y > 0.35 && y < 0.7 ? smooth(w * 2, 0, Math.abs(x - br)) : 0;
        double glow = Math.exp(-Math.abs(x - bx) * 18) * 0.5 * smooth(0.95, 0.6, y);
        c = screen(c, p[2], glow);
        c = mix(c, p[3], Math.max(bolt, branch * 0.8));
        // rain
        double r = Math.abs(Math.sin((x * 80 + y * 25)) * Math.sin(y * 9 + x * 3));
        if (hash((long) (x * 120 + y * 40), (long) (y * 30), seed) < 0.06) c = mix(c, p[3], 0.25 * r);
        return c;
    }

    private static int tiger(int[] p, int v, long seed, double x, double y) {
        double warp = fbm(x * 4, y * 4, seed, 4);
        double stripe = Math.sin(y * 34 + warp * 7 + Math.sin(x * 9 + v) * 1.2);
        double taper = Math.abs(x - 0.3125) / 0.3125; // stripes thin out towards the middle
        double thick = 0.35 + 0.35 * fbm(x * 6, y * 12, seed + 3, 3) - taper * 0.25;
        int c = grad(0.5 + 0.4 * Math.sin(x * 5) + y * 0.2, p[2], mix(p[2], p[3], 0.45));
        c = shade(c, 0.9 + 0.2 * fbm(x * 40, y * 40, seed, 2));
        double t = smooth(1 - thick, 1 - thick + 0.08, stripe);
        return mix(c, p[0], t);
    }

    private static int leopard(int[] p, int v, long seed, double x, double y, double px) {
        double[] vo = voronoi(x * 9, y * 9, seed);
        double d1 = vo[0];
        int c = shade(mix(p[2], p[3], 0.3 + 0.3 * fbm(x * 3, y * 3, seed, 3)), 0.92 + 0.15 * fbm(x * 50, y * 50, seed, 2));
        double size = 0.2 + 0.1 * hash((long) vo[2], (long) vo[3], seed + 7);
        double ring = Math.abs(d1 - size) - 0.06;
        double breaks = fbm(x * 45, y * 45, seed + 2, 2);
        if (ring < 0 && breaks > 0.42) c = p[0];
        else if (d1 < size - 0.05) c = mix(c, p[1], 0.55);
        return c;
    }

    private static int camo(int[] p, int v, long seed, double x, double y) {
        double n1 = fbm(x * 4, y * 4, seed, 4), n2 = fbm(x * 4 + 9, y * 4, seed + 5, 4), n3 = fbm(x * 6, y * 6, seed + 9, 3);
        if (v == 4) { // digital: pixel blocks
            double q = 48;
            double gx = Math.floor(x * q) / q, gy = Math.floor(y * q) / q;
            n1 = fbm(gx * 4, gy * 4, seed, 4);
            n2 = fbm(gx * 4 + 9, gy * 4, seed + 5, 4);
            n3 = fbm(gx * 6, gy * 6, seed + 9, 3);
        }
        int c = p[1];
        if (n1 > 0.52) c = p[2];
        if (n2 > 0.56) c = p[0];
        if (n3 > 0.6) c = p[3];
        return shade(c, 0.95 + 0.08 * fbm(x * 60, y * 60, seed, 2));
    }

    private static int plaid(int[] p, int v, long seed, double x, double y) {
        double s = 10;
        double gx = (x * s) % 1, gy = (y * s / 1.6) % 1;
        int cx = gx < 0.4 ? p[1] : gx < 0.5 ? p[3] : gx < 0.8 ? p[0] : p[2];
        int cy = gy < 0.4 ? p[1] : gy < 0.5 ? p[3] : gy < 0.8 ? p[0] : p[2];
        boolean twill = ((int) Math.floor((x + y) * 320) & 1) == 0;
        int c = twill ? mix(cx, cy, 0.35) : mix(cy, cx, 0.35);
        return shade(c, 0.95 + 0.07 * Math.sin((x - y) * 900));
    }

    private static int splatter(int[] p, int v, long seed, double x, double y, double px) {
        int c = mix(p[3], 0xFFFFFF, 0.3);
        if (v % 2 == 1) c = p[0];
        for (int i = 0; i < 4; i++) {
            int col = p[i];
            if (col == c) col = p[(i + 2) % 4];
            for (int k = 0; k < 6; k++) {
                double cx = hash(i, k, seed) * 0.625, cy = hash(i, k + 9, seed);
                double r = 0.04 + 0.08 * hash(i, k + 20, seed);
                double dx = x - cx, dy = y - cy;
                double ang = Math.atan2(dy, dx), dd = Math.hypot(dx, dy);
                double edge = r * (1 + 0.35 * fbm(ang * 2 + k, i, seed, 3) + 0.25 * Math.pow(Math.max(0, Math.sin(ang * (5 + k))), 8) * 3);
                if (dd < edge) c = col;
                // drips downwards
                if (dy > 0 && Math.abs(dx) < r * 0.12 * hash(i, k + 40, seed) && dy < r * (2 + 4 * hash(i, k + 50, seed))) c = col;
                // little drops around
                double gx = x * 60, gy = y * 60;
                if (dd < edge * 2.2 && hash((long) gx, (long) gy, seed + i * 7 + k) < 0.05 && Math.hypot(gx % 1 - 0.5, gy % 1 - 0.5) < 0.35) c = col;
            }
        }
        return c;
    }

    private static int glitch(int[] p, int v, long seed, double x, double y) {
        double row = Math.floor(y * 64);
        double shift = hash((long) row, 1, seed) < 0.18 ? (hash((long) row, 2, seed) - 0.5) * 0.15 : 0;
        double gx = x + shift;
        double base = fbm(gx * 3, y * 3, seed, 4);
        int c = grad(base, p[0], p[1], p[2]);
        // blocks
        double bx = Math.floor(gx * 18), by = Math.floor(y * 30);
        if (hash((long) bx, (long) by, seed + 5) < 0.08) c = hash((long) bx, (long) by, seed + 6) < 0.5 ? p[3] : p[2];
        // colour split
        double r2 = fbm((gx + 0.01) * 3, y * 3, seed, 4), b2 = fbm((gx - 0.01) * 3, y * 3, seed, 4);
        int r = (int) Math.min(255, ((c >> 16) & 255) * (0.8 + r2 * 0.5)), b = (int) Math.min(255, (c & 255) * (0.8 + b2 * 0.5));
        c = (r << 16) | (c & 0x00FF00) | b;
        // scanlines
        if (((int) Math.floor(y * 256)) % 3 == 0) c = shade(c, 0.8);
        return c;
    }

    private static int kintsugi(int[] p, int v, long seed, double x, double y, double px) {
        double wx = x + 0.03 * fbm(x * 9, y * 9, seed, 3), wy = y + 0.03 * fbm(x * 9 + 3, y * 9, seed, 3);
        double[] vo = voronoi(wx * 3.5, wy * 3.5, seed);
        double crack = vo[1] - vo[0];
        int c = shade(mix(p[0], p[1], 0.3 + 0.4 * hash((long) vo[2], (long) vo[3], seed)), 0.85 + 0.25 * fbm(x * 30, y * 30, seed, 3));
        c = screen(c, 0xFFFFFF, Math.exp(-Math.pow((x - 0.2) * 3, 2) - Math.pow((y - 0.25) * 2, 2)) * 0.12);
        double w = 0.03 + 0.02 * fbm(x * 12, y * 12, seed + 4, 2);
        double gold = smooth(w, w * 0.5, crack);
        int g = grad(0.5 + 0.5 * Math.sin((x + y) * 50), shade(p[2], 0.8), p[2], p[3]);
        return mix(c, g, gold);
    }

    private static int spiral(int[] p, int v, long seed, double x, double y) {
        double cx = 0.3125, cy = 0.42;
        double dx = x - cx, dy = y - cy;
        double r = Math.hypot(dx, dy), a = Math.atan2(dy, dx);
        double arms = v % 2 == 0 ? 2 : 3;
        double t = Math.sin(a * arms + Math.log(r + 0.01) * (6 + v) * (v == 4 ? -1 : 1));
        int c = grad(0.5 + 0.5 * t, p[0], p[1], p[2]);
        c = screen(c, p[3], Math.exp(-r * 9) * 0.9);
        c = mix(c, p[0], smooth(0.35, 0.8, r) * 0.6);
        return c;
    }

    private static int rain(int[] p, int v, long seed, double x, double y, double px) {
        // a blurred city at night behind wet glass
        int c = grad(y, p[0], p[1], mix(p[1], p[0], 0.5));
        for (int i = 0; i < 18; i++) { // bokeh lights
            double bx = hash(i, 1, seed) * 0.625, by = 0.2 + hash(i, 2, seed) * 0.7, br = 0.03 + 0.05 * hash(i, 3, seed);
            double dd = Math.hypot(x - bx, y - by);
            c = screen(c, i % 3 == 0 ? p[3] : p[2], smooth(br, br * 0.8, dd) * 0.45);
        }
        // drops: a few round ones and their trails
        double gx = x * 22, gy = y * 14;
        int ix = (int) Math.floor(gx), iy = (int) Math.floor(gy);
        for (int oy = -1; oy <= 0; oy++) {
            int cy = iy + oy;
            if (hash(ix, cy, seed) < 0.3) {
                double dx = gx - (ix + 0.5 + (hash(ix, cy, seed + 1) - 0.5) * 0.4), dy = gy - (cy + 0.5);
                double rr = 0.18 + 0.12 * hash(ix, cy, seed + 2);
                double dd = Math.hypot(dx, dy * 1.2);
                if (dd < rr) {
                    c = mix(c, mix(p[3], 0xFFFFFF, 0.4), 0.25 + 0.5 * smooth(rr * 0.4, 0, Math.hypot(dx + rr * 0.3, dy + rr * 0.3)));
                    c = mix(c, p[0], smooth(rr * 0.75, rr, dd) * 0.5);
                }
                if (dy < -rr && dy > -2.5 && Math.abs(dx) < 0.03) c = mix(c, p[3], 0.2);
            }
        }
        return c;
    }

    // ------------------------------------------------------------------ shapes (signed distance: < 0 inside)

    static double starSdf(double x, double y, double r, double ri, int n) {
        double[][] pts = new double[n * 2][];
        for (int i = 0; i < n * 2; i++) {
            double ang = Math.PI * i / n, rr = i % 2 == 0 ? r : ri;
            pts[i] = new double[]{Math.sin(ang) * rr, -Math.cos(ang) * rr};
        }
        return polySdf(x, y, pts);
    }

    private static double diamondSdf(double x, double y) {
        double top = Math.abs(x) * 1.4 + Math.abs(y + 0.03) * 0.9 - 0.13;
        return top;
    }

    private static double melonSdf(double x, double y) {
        double body = Math.hypot(x / 1.1, y) - 0.12;
        double leaf = Math.hypot(x - 0.06, (y + 0.14) * 1.8) - 0.05;
        return Math.min(body, leaf);
    }

    private static double crownSdf(double x, double y) {
        if (y > 0.08 || y < -0.15 || Math.abs(x) > 0.15) return 0.05;
        double spikes = -0.04 - 0.1 * Math.abs(Math.cos(x * Math.PI / 0.15 * 1.0));
        return y > spikes ? -0.01 : 0.02;
    }

    private static double boltSdf(double x, double y) {
        // a zig-zag bolt as a polygon
        double[][] pts = {{0.05, -0.19}, {-0.07, 0.02}, {0.0, 0.02}, {-0.05, 0.19}, {0.08, -0.04}, {0.01, -0.04}, {0.07, -0.19}};
        return polySdf(x, y, pts);
    }

    /** Signed distance to a closed polygon. */
    static double polySdf(double x, double y, double[][] v) {
        double d = 1e9;
        boolean inside = false;
        for (int i = 0, j = v.length - 1; i < v.length; j = i++) {
            double ex = v[j][0] - v[i][0], ey = v[j][1] - v[i][1];
            double wx = x - v[i][0], wy = y - v[i][1];
            double t = Math.max(0, Math.min(1, (wx * ex + wy * ey) / (ex * ex + ey * ey)));
            d = Math.min(d, Math.hypot(wx - ex * t, wy - ey * t));
            if ((v[i][1] > y) != (v[j][1] > y) && x < (v[j][0] - v[i][0]) * (y - v[i][1]) / (v[j][1] - v[i][1]) + v[i][0]) inside = !inside;
        }
        return inside ? -d : d;
    }

    // ------------------------------------------------------------------ math

    private static double hexEdgeDist(double x, double y) {
        double ax = Math.abs(x), ay = Math.abs(y);
        return 0.5 - Math.max(ax * 0.866025 + ay * 0.5, ay);
    }

    /** The hexagon cell around (x, y): center x, center y, distance to its edge. */
    private static double[] hexCell(double x, double y) {
        double r = 1, h = Math.sqrt(3);
        double ax = Math.floor(x / 1.5), bx = ax;
        double best = -9, cx = 0, cy = 0;
        for (int i = -1; i <= 1; i++) {
            double col = ax + i;
            double ox = col * 1.5, oy = (Math.floorMod((long) col, 2) == 1) ? h / 2 : 0;
            double row = Math.round((y - oy) / h);
            for (int j = -1; j <= 1; j++) {
                double ccx = ox, ccy = (row + j) * h + oy;
                double dx = (x - ccx), dy = (y - ccy);
                double e = hexEdge(dx, dy);
                if (e > best) { best = e; cx = ccx; cy = ccy; }
            }
        }
        return new double[]{cx, cy, best};
    }

    private static double hexEdge(double dx, double dy) {
        double ax = Math.abs(dx), ay = Math.abs(dy);
        return 0.866 - Math.max(ay, ax * 0.866 + ay * 0.5);
    }

    /** Voronoi: distance to the nearest and second nearest cell point, and the nearest cell. */
    static double[] voronoi(double x, double y, long seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double d1 = 9, d2 = 9, cx = 0, cy = 0;
        for (int j = -1; j <= 1; j++)
            for (int i = -1; i <= 1; i++) {
                int gx = ix + i, gy = iy + j;
                double px = gx + hash(gx, gy, seed), py = gy + hash(gx, gy, seed + 31);
                double dd = Math.hypot(x - px, y - py);
                if (dd < d1) { d2 = d1; d1 = dd; cx = gx; cy = gy; } else if (dd < d2) d2 = dd;
            }
        return new double[]{d1, d2, cx, cy};
    }

    static double hash(long x, long y, long seed) {
        long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ seed * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 27;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Gradient noise in 0..1. */
    static double noise(double x, double y, long seed) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double fx = x - ix, fy = y - iy;
        double u = fx * fx * fx * (fx * (fx * 6 - 15) + 10), v = fy * fy * fy * (fy * (fy * 6 - 15) + 10);
        double a = dot(ix, iy, fx, fy, seed), b = dot(ix + 1, iy, fx - 1, fy, seed);
        double c = dot(ix, iy + 1, fx, fy - 1, seed), d = dot(ix + 1, iy + 1, fx - 1, fy - 1, seed);
        return 0.5 + 0.7 * (a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v);
    }

    private static double dot(int ix, int iy, double dx, double dy, long seed) {
        double ang = hash(ix, iy, seed) * Math.PI * 2;
        return Math.cos(ang) * dx + Math.sin(ang) * dy;
    }

    static double fbm(double x, double y, long seed, int oct) {
        double s = 0, a = 0.5, n = 0;
        for (int i = 0; i < oct; i++) {
            s += a * noise(x, y, seed + i * 101);
            n += a;
            x = x * 2.03 + 17.1;
            y = y * 2.03 + 3.7;
            a *= 0.5;
        }
        return s / n;
    }

    static double smooth(double e0, double e1, double x) {
        double t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
        return t * t * (3 - 2 * t);
    }

    static int mix(int a, int b, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    static int grad(double t, int... cols) {
        t = Math.max(0, Math.min(1, t)) * (cols.length - 1);
        int i = Math.min(cols.length - 2, (int) Math.floor(t));
        return mix(cols[i], cols[i + 1], t - i);
    }

    static int shade(int c, double f) {
        int r = (int) Math.min(255, Math.max(0, ((c >> 16) & 255) * f));
        int g = (int) Math.min(255, Math.max(0, ((c >> 8) & 255) * f));
        int b = (int) Math.min(255, Math.max(0, (c & 255) * f));
        return (r << 16) | (g << 8) | b;
    }

    static int screen(int c, int light, double t) {
        t = Math.max(0, Math.min(1, t));
        int r = 255 - (255 - ((c >> 16) & 255)) * (255 - (int) (((light >> 16) & 255) * t)) / 255;
        int g = 255 - (255 - ((c >> 8) & 255)) * (255 - (int) (((light >> 8) & 255) * t)) / 255;
        int b = 255 - (255 - (c & 255)) * (255 - (int) ((light & 255) * t)) / 255;
        return (r << 16) | (g << 8) | b;
    }

    static double lum(int c) {
        return (0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255)) / 255.0;
    }
}
