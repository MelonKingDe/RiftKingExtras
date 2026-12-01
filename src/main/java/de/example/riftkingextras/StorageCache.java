package de.example.riftkingextras;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Remembers the content of every storage page you open (ender chest pages and backpacks), per SkyBlock profile, and
 * saves it in config/riftkingextras/storage/. Saved pages are loaded ahead of time: the files are read and parsed on a
 * background thread as soon as the profile is known, and the items are built a few at a time every tick (at most a
 * couple of milliseconds), so the storage screen opens with all pages ready and without a stutter.
 */
final class StorageCache {
    private static final Map<String, StoragePage> PAGES = new ConcurrentHashMap<>();   // "profile|EC3" -> page
    private static final Map<String, JsonObject> PARSED = new ConcurrentHashMap<>();   // read from disk, items not built yet
    private static final Set<String> PRELOADED_PROFILES = ConcurrentHashMap.newKeySet();
    private static final long BUILD_BUDGET_NANOS = 2_000_000L; // per tick, outside the storage screen
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "riftkingextras-storage-io");
        t.setDaemon(true);
        return t;
    });

    // the page menu that is open right now
    private static AbstractContainerMenu lastMenu = null;
    private static int openTicks = 0;
    private static int readTicks = 0;
    private static String liveKey = null;
    private static boolean liveDirty = false;

    private StorageCache() {}

    private static String fullKey(String pageKey) {
        return StatsTracker.profileName + "|" + pageKey;
    }

    // ---------- every tick ----------

    static void tick(Minecraft mc) {
        if (!RkeConfig.storageOverlay || mc.level == null) return;
        preload(StatsTracker.profileName);
        buildParsed(mc, BUILD_BUDGET_NANOS);

        if (mc.gui.screen() instanceof AbstractContainerScreen<?> screen) {
            StorageTitles.Page page = StorageTitles.parse(ScoreboardModel.plain(screen.getTitle()));
            AbstractContainerMenu menu = ((AbstractContainerScreenAccessor) screen).riftkingextras$getMenu();
            if (page != null && menu instanceof ChestMenu chest) {
                String key = fullKey(page.key());
                if (liveKey != null && !liveKey.equals(key)) finishLive(mc); // went straight to another page
                if (menu != lastMenu) {
                    lastMenu = menu;
                    openTicks = 0;
                    readTicks = 0;
                }
                openTicks++;
                if (++readTicks % 10 == 1) read(chest, page, key);
                return;
            }
        }
        lastMenu = null;
        openTicks = 0;
        if (liveKey != null) finishLive(mc);
    }

    // ---------- reading the open page ----------

    private static void read(ChestMenu chest, StorageTitles.Page page, String key) {
        int rows = chest.getRowCount();
        int count = Math.min(rows * 9, chest.slots.size());
        StoragePage old = PAGES.get(key);
        boolean changed = old == null || old.rows != rows;
        boolean any = false;
        ItemStack[] stacks = new ItemStack[rows * 9];
        for (int i = 0; i < stacks.length; i++) {
            ItemStack now = i < count ? chest.slots.get(i).getItem() : ItemStack.EMPTY;
            if (!now.isEmpty()) any = true;
            if (!changed && (i >= old.stacks.length || !ItemStack.matches(now, old.stacks[i]))) changed = true;
            stacks[i] = now;
        }
        if (!any && openTicks < 20) return; // the items may not have arrived yet
        if (!changed) return;              // nothing moved: no new copy, no new search text
        for (int i = 0; i < stacks.length; i++) stacks[i] = stacks[i].copy();
        PARSED.remove(key);                // the live page is newer than the file
        PAGES.put(key, new StoragePage(page.key(), rows, stacks, System.currentTimeMillis()));
        liveKey = key;
        liveDirty = true;
    }

    /** The page was closed: write it to its file (encoding here, writing in the background). */
    private static void finishLive(Minecraft mc) {
        String key = liveKey;
        liveKey = null;
        if (key == null || !liveDirty) return;
        liveDirty = false;
        StoragePage page = PAGES.get(key);
        if (page == null || mc.level == null) return;

        String profile = key.substring(0, key.indexOf('|'));
        JsonArray items = new JsonArray();
        for (ItemStack stack : page.stacks) items.add(EquipmentStore.encode(stack, mc.level.registryAccess()));
        JsonObject root = new JsonObject();
        root.addProperty("rows", page.rows);
        root.addProperty("time", page.time);
        root.add("items", items);
        String text = root.toString();
        Path file = dir(profile).resolve(page.key + ".json");
        IO.execute(() -> {
            try {
                Files.createDirectories(file.getParent());
                Files.writeString(file, text);
            } catch (IOException ignored) {
                // the page just is not saved
            }
        });
    }

    // ---------- loading saved pages ----------

    private static Path dir(String profile) {
        String safe = profile.replaceAll("[^A-Za-z0-9_-]", "_");
        return FabricLoader.getInstance().getConfigDir().resolve("riftkingextras").resolve("storage").resolve(safe);
    }

    /** Reads and parses all saved pages of a profile on the background thread (once per profile). */
    private static void preload(String profile) {
        if (!PRELOADED_PROFILES.add(profile)) return;
        Path folder = dir(profile);
        IO.execute(() -> {
            if (!Files.isDirectory(folder)) return;
            try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.json")) {
                for (Path file : files) {
                    String name = file.getFileName().toString();
                    String key = profile + "|" + name.substring(0, name.length() - 5);
                    if (PAGES.containsKey(key)) continue;
                    try {
                        PARSED.put(key, JsonParser.parseString(Files.readString(file)).getAsJsonObject());
                    } catch (IOException | RuntimeException ignored) {
                        // a broken file is skipped
                    }
                }
            } catch (IOException ignored) {
                // no saved pages
            }
        });
    }

    /** Builds the items of parsed pages until the time budget is used up. */
    static void buildParsed(Minecraft mc, long budgetNanos) {
        if (PARSED.isEmpty() || mc.level == null) return;
        long end = System.nanoTime() + budgetNanos;
        Iterator<Map.Entry<String, JsonObject>> it = PARSED.entrySet().iterator();
        while (it.hasNext() && System.nanoTime() < end) {
            Map.Entry<String, JsonObject> e = it.next();
            it.remove();
            String key = e.getKey();
            if (PAGES.containsKey(key)) continue; // a live copy is newer
            try {
                JsonObject root = e.getValue();
                int rows = root.get("rows").getAsInt();
                JsonArray items = root.getAsJsonArray("items");
                ItemStack[] stacks = new ItemStack[rows * 9];
                for (int i = 0; i < stacks.length; i++) {
                    stacks[i] = i < items.size()
                            ? EquipmentStore.decode(items.get(i).getAsString(), mc.level.registryAccess()) : ItemStack.EMPTY;
                }
                String pageKey = key.substring(key.indexOf('|') + 1);
                PAGES.put(key, new StoragePage(pageKey, rows, stacks, root.get("time").getAsLong()));
            } catch (RuntimeException ignored) {
                // a broken page is skipped
            }
        }
    }

    /** The page of the current profile, or null if it was never seen (or is still loading). */
    static StoragePage peek(String pageKey) {
        return PAGES.get(fullKey(pageKey));
    }

    /** True while saved pages of the current profile are still being loaded. */
    static boolean loading() {
        String prefix = StatsTracker.profileName + "|";
        for (String key : PARSED.keySet()) if (key.startsWith(prefix)) return true;
        return false;
    }
}
