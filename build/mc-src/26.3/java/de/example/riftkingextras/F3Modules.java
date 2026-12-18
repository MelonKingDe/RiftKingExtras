package de.example.riftkingextras;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.lang.reflect.Method;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The modules of the better F3 screen and their lines. Every line has a key (to switch it off), a name and a value;
 * a value of null hides the line (e.g. no target). Values that need internal Minecraft names are read by name at
 * runtime, so a different name in a version only hides that one line.
 */
final class F3Modules {
    record Line(String key, String name, String value) {}

    /** The module ids with their titles, in the order of the editor. */
    static final Map<String, String> TITLES = new LinkedHashMap<>();

    static {
        TITLES.put("minecraft", "Minecraft");
        TITLES.put("fps", "FPS");
        TITLES.put("server", "Server");
        TITLES.put("coords", "Coordinates");
        TITLES.put("chunks", "Chunks");
        TITLES.put("location", "Location");
        TITLES.put("entity", "Entities");
        TITLES.put("skyblock", "SkyBlock");
        TITLES.put("system", "System");
        TITLES.put("misc", "Miscellaneous");
        TITLES.put("target", "Target");
        TITLES.put("help", "Help");
        TITLES.put("space", "Empty line");
    }

    /** The line keys of every module (for the editor). */
    static final Map<String, String[]> LINE_KEYS = new LinkedHashMap<>();

    static {
        LINE_KEYS.put("minecraft", new String[]{"version"});
        LINE_KEYS.put("fps", new String[]{"fps", "vsync", "limit"});
        LINE_KEYS.put("server", new String[]{"brand", "ping", "tps", "players"});
        LINE_KEYS.put("coords", new String[]{"xyz", "block", "chunk", "facing", "rotation"});
        LINE_KEYS.put("chunks", new String[]{"loaded", "render", "simulation"});
        LINE_KEYS.put("location", new String[]{"dimension", "biome", "light", "day", "localtime"});
        LINE_KEYS.put("entity", new String[]{"entities", "players"});
        LINE_KEYS.put("skyblock", new String[]{"area", "profile", "purse"});
        LINE_KEYS.put("system", new String[]{"java", "memory", "allocated", "cpu", "gpu", "display", "os"});
        LINE_KEYS.put("misc", new String[]{"gamemode", "speed", "health"});
        LINE_KEYS.put("target", new String[]{"block", "blockpos", "fluid", "entity"});
        LINE_KEYS.put("help", new String[]{"f3help"});
        LINE_KEYS.put("space", new String[]{});
    }

    private F3Modules() {}

    static boolean exists(String id) {
        return TITLES.containsKey(id);
    }

    // ------------------------------------------------------------------ helpers

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static String gpuName = null;

    private static String f1(double v) {
        return String.format(Locale.US, "%.1f", v);
    }

    private static String f3(double v) {
        return String.format(Locale.US, "%.3f", v);
    }

    private static Object call(Object target, String... names) {
        if (target == null) return null;
        for (String name : names) {
            try {
                Method m = target.getClass().getMethod(name);
                return m.invoke(target);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // try the next name
            }
        }
        return null;
    }

    private static String gpu() {
        if (gpuName != null) return gpuName;
        try {
            Class<?> gl = Class.forName("org.lwjgl.opengl.GL11");
            int renderer = gl.getField("GL_RENDERER").getInt(null);
            Object name = gl.getMethod("glGetString", int.class).invoke(null, renderer);
            gpuName = name == null ? "?" : name.toString();
        } catch (Throwable t) {
            gpuName = "?";
        }
        return gpuName;
    }

    private static String facing(LocalPlayer p) {
        String dir = p.getDirection().toString().toLowerCase(Locale.ROOT);
        String towards = switch (dir) {
            case "north" -> "-Z";
            case "south" -> "+Z";
            case "west" -> "-X";
            case "east" -> "+X";
            default -> "";
        };
        return dir + " (towards " + towards + ")";
    }

    private static String dimension(Minecraft mc) {
        String raw = mc.level.dimension().toString(); // ResourceKey[minecraft:dimension / minecraft:overworld]
        int slash = raw.lastIndexOf(" / ");
        return slash >= 0 ? raw.substring(slash + 3).replace("]", "") : raw;
    }

    private static String scoreboardValue(String prefix) {
        try {
            ScoreboardReader.Board board = ScoreboardReader.read(Minecraft.getInstance());
            if (board == null) return null;
            for (Component line : board.lines()) {
                String s = ScoreboardModel.plain(line).trim();
                if (prefix == null) {
                    if (s.startsWith("⏣") || s.startsWith("ф")) return s.substring(1).trim(); // the area line
                } else if (s.startsWith(prefix)) {
                    return s.substring(prefix.length()).trim();
                }
            }
        } catch (RuntimeException ignored) {
            // no scoreboard
        }
        return null;
    }

    // ------------------------------------------------------------------ the lines

    static List<Line> lines(String id) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        List<Line> out = new ArrayList<>();
        if (p == null || mc.level == null) return out;
        try {
            switch (id) {
                case "minecraft" -> {
                    Object version = call(SharedConstants.getCurrentVersion(), "name", "getName", "id", "getId");
                    out.add(new Line("version", "Minecraft", (version == null ? "?" : version.toString())
                            + " (" + mc.getLaunchedVersion() + ")"));
                }
                case "fps" -> {
                    out.add(new Line("fps", "FPS", String.valueOf(mc.getFps())));
                    out.add(new Line("vsync", "VSync", mc.options.enableVsync().get() ? "on" : "off"));
                    int limit = mc.options.framerateLimit().get();
                    out.add(new Line("limit", "Limit", limit >= 260 ? "unlimited" : String.valueOf(limit)));
                }
                case "server" -> {
                    Object brand = call(p.connection, "serverBrand", "getServerBrand");
                    out.add(new Line("brand", "Server", brand == null ? (mc.isLocalServer() ? "Integrated" : "?") : brand.toString()));
                    int ping = NetStats.ping(mc);
                    out.add(new Line("ping", "Ping", ping >= 0 ? ping + " ms" : "-"));
                    double tps = NetStats.tps();
                    out.add(new Line("tps", "TPS", tps > 0 ? f1(tps) : "-"));
                    out.add(new Line("players", "Players", String.valueOf(p.connection.getOnlinePlayers().size())));
                }
                case "coords" -> {
                    BlockPos b = p.blockPosition();
                    out.add(new Line("xyz", "XYZ", f3(p.getX()) + " / " + f3(p.getY()) + " / " + f3(p.getZ())));
                    out.add(new Line("block", "Block", b.getX() + " " + b.getY() + " " + b.getZ()));
                    out.add(new Line("chunk", "Chunk", (b.getX() & 15) + " " + (b.getY() & 15) + " " + (b.getZ() & 15)
                            + " in " + (b.getX() >> 4) + " " + (b.getY() >> 4) + " " + (b.getZ() >> 4)));
                    out.add(new Line("facing", "Facing", facing(p)));
                    out.add(new Line("rotation", "Rotation", f1(net.minecraft.util.Mth.wrapDegrees(p.getYRot())) + " / " + f1(p.getXRot())));
                }
                case "chunks" -> {
                    out.add(new Line("loaded", "Loaded chunks", String.valueOf(mc.level.getChunkSource().getLoadedChunksCount())));
                    out.add(new Line("render", "Render distance", mc.options.renderDistance().get() + " chunks"));
                    out.add(new Line("simulation", "Simulation distance", mc.options.simulationDistance().get() + " chunks"));
                }
                case "location" -> {
                    BlockPos b = p.blockPosition();
                    out.add(new Line("dimension", "Dimension", dimension(mc)));
                    out.add(new Line("biome", "Biome", mc.level.getBiome(b).getRegisteredName()));
                    out.add(new Line("light", "Light", mc.level.getBrightness(LightLayer.SKY, b) + " sky, "
                            + mc.level.getBrightness(LightLayer.BLOCK, b) + " block"));
                    Object dayTime = call(mc.level, "getDayTime");
                    if (dayTime instanceof Long t) out.add(new Line("day", "Day", String.valueOf(t / 24000L)));
                    out.add(new Line("localtime", "Local time", LocalTime.now().format(CLOCK)));
                }
                case "entity" -> {
                    out.add(new Line("entities", "Entities", String.valueOf(mc.level.getEntityCount())));
                    out.add(new Line("players", "Players near", String.valueOf(mc.level.players().size())));
                }
                case "skyblock" -> {
                    if (!SkyBlockState.onSkyBlock) break;
                    String area = scoreboardValue(null);
                    if (area != null) out.add(new Line("area", "Area", area));
                    out.add(new Line("profile", "Profile", StatsTracker.profileName));
                    String purse = scoreboardValue("Purse:");
                    if (purse == null) purse = scoreboardValue("Piggy:");
                    if (purse != null) out.add(new Line("purse", "Purse", purse));
                }
                case "system" -> {
                    Runtime rt = Runtime.getRuntime();
                    long max = rt.maxMemory(), total = rt.totalMemory(), used = total - rt.freeMemory();
                    out.add(new Line("java", "Java", System.getProperty("java.version") + " " + (System.getProperty("os.arch").contains("64") ? "64bit" : "32bit")));
                    out.add(new Line("memory", "Memory", (used * 100 / max) + "% " + (used >> 20) + " / " + (max >> 20) + " MB"));
                    out.add(new Line("allocated", "Allocated", (total * 100 / max) + "% " + (total >> 20) + " MB"));
                    String cpu = System.getenv("PROCESSOR_IDENTIFIER");
                    out.add(new Line("cpu", "CPU", rt.availableProcessors() + "x " + (cpu != null ? cpu : System.getProperty("os.arch"))));
                    out.add(new Line("gpu", "GPU", gpu()));
                    out.add(new Line("display", "Display", mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight()));
                    out.add(new Line("os", "OS", System.getProperty("os.name")));
                }
                case "misc" -> {
                    Object mode = mc.gameMode == null ? null : call(mc.gameMode, "getPlayerMode");
                    if (mode != null) out.add(new Line("gamemode", "Game mode", mode.toString().toLowerCase(Locale.ROOT)));
                    double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
                    out.add(new Line("speed", "Speed", f1(Math.sqrt(dx * dx + dz * dz) * 20) + " blocks/s"));
                    out.add(new Line("health", "Health", f1(p.getHealth()) + " / " + f1(p.getMaxHealth())));
                }
                case "target" -> {
                    HitResult hit = mc.hitResult;
                    if (hit instanceof BlockHitResult bh && hit.getType() == HitResult.Type.BLOCK) {
                        BlockState state = mc.level.getBlockState(bh.getBlockPos());
                        out.add(new Line("block", "Looking at", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()));
                        BlockPos tp = bh.getBlockPos();
                        out.add(new Line("blockpos", "Target block", tp.getX() + " " + tp.getY() + " " + tp.getZ()));
                        if (!state.getFluidState().isEmpty()) {
                            out.add(new Line("fluid", "Fluid", BuiltInRegistries.FLUID.getKey(state.getFluidState().getType()).toString()));
                        }
                    }
                    Entity e = mc.crosshairPickEntity;
                    if (e == null && hit instanceof EntityHitResult eh) e = eh.getEntity();
                    if (e != null) out.add(new Line("entity", "Target entity", BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString()));
                }
                case "help" -> out.add(new Line("f3help", "Help", "F3 + Q for the key list"));
                default -> {
                    // "space": an empty line
                }
            }
        } catch (RuntimeException ignored) {
            // a module that fails shows what it had
        }
        return out;
    }
}
