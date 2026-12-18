package de.example.riftkingextras;

import com.google.common.hash.HashCode;

import java.lang.reflect.Field;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Decides when a server resource pack does not need to be loaded again. The entries of the pack manager are read by
 * field name (id, hash, activationStatus); if those names differ in a Minecraft version, nothing is skipped or kept and
 * Minecraft behaves as normal.
 */
public final class ServerPackKeeper {
    /** skip = do not load this push; dropKept = the kept pack that may be removed now (or null). */
    public record Decision(boolean skip, UUID dropKept) {}

    private static final Decision NORMAL = new Decision(false, null);
    private static UUID keptId = null;
    private static HashCode keptHash = null;
    private static boolean broken = false;

    private ServerPackKeeper() {}

    static boolean isSkyBlockPack(URL url) {
        return url != null && "https".equalsIgnoreCase(url.getProtocol())
                && "resourcepacks.hypixel.net".equalsIgnoreCase(url.getHost()) && url.getPath().startsWith("/SkyBlock/");
    }

    // ------------------------------------------------------------------ reading the entries

    private static Object get(Object entry, String name) {
        for (Class<?> c = entry.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(entry);
            } catch (NoSuchFieldException e) {
                // look in the super class
            } catch (ReflectiveOperationException | RuntimeException e) {
                return null;
            }
        }
        return null;
    }

    private static boolean active(Object entry) {
        Object status = get(entry, "activationStatus");
        return status != null && status.toString().equals("ACTIVE");
    }

    /** The ids of all packs the manager knows. */
    public static List<UUID> ids(List<?> packs) {
        List<UUID> out = new ArrayList<>();
        for (Object entry : packs) {
            if (get(entry, "id") instanceof UUID id && !out.contains(id)) out.add(id);
        }
        return out;
    }

    private static Object entry(List<?> packs, UUID id) {
        for (Object entry : packs) if (id.equals(get(entry, "id"))) return entry;
        return null;
    }

    // ------------------------------------------------------------------ decisions

    public static Decision onPush(UUID id, URL url, HashCode hash, List<?> packs) {
        if (!MiscConfig.keepServerPacks || broken || hash == null) return NORMAL;
        try {
            // the same content is already active (under this or another id): nothing to load
            for (Object entry : packs) {
                if (active(entry) && hash.equals(get(entry, "hash"))) {
                    if (isSkyBlockPack(url) && get(entry, "id") instanceof UUID existing) {
                        keptId = existing;
                        keptHash = hash;
                    }
                    return new Decision(true, null);
                }
            }
            if (isSkyBlockPack(url)) {
                UUID old = keptId != null && !keptId.equals(id) && !Objects.equals(keptHash, hash) ? keptId : null;
                keptId = id;
                keptHash = hash;
                return new Decision(false, old);
            }
            return NORMAL;
        } catch (RuntimeException e) {
            broken = true;
            return NORMAL;
        }
    }

    /** True if this pop must not happen: it is the kept SkyBlock pack and it is loaded. */
    public static boolean keep(UUID id, List<?> packs) {
        if (!MiscConfig.keepServerPacks || broken || keptId == null || !keptId.equals(id)) return false;
        Object entry = entry(packs, id);
        return entry != null && active(entry);
    }

    /** The kept SkyBlock pack if it is loaded and should stay, else null. */
    public static UUID keptActive(List<?> packs) {
        if (!MiscConfig.keepServerPacks || broken || keptId == null) return null;
        Object entry = entry(packs, keptId);
        return entry != null && active(entry) ? keptId : null;
    }
}
