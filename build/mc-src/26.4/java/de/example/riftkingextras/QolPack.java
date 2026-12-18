package de.example.riftkingextras;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import de.example.riftkingextras.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.AABB;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Quality-of-life pack: fullbright, auto sprint, no front camera, hotbar scroll lock, sound blocker, player block list,
 * chat rules, command shortcuts, item protection, hidden damage numbers, command tooltips in chat, page / wardrobe
 * keys in menus, recipe lookup key, active pet highlight; dungeon key alerts, secret chime, quick close, miniboss /
 * secret bat / Spirit Bow highlights, duplicate class alert, mask timers; Kuudra hitbox and Fresh Tools timer; slayer
 * spawn timer, fire pillar alert, attunement spam filter, miniboss and chalice highlights; rare sea creature, hunting
 * mob highlights, shard tracker, Huntaxe lock and Garden plot borders.
 */
public final class QolPack {
    private QolPack() {}

    private static FunConfig.D c() {
        return FunConfig.c;
    }

    private static KeyMapping protectKey, recipeKey;
    private static final List<double[]> BOXES = new ArrayList<>(); // minX..maxZ, color
    private static int ticks = 0;

    static void init(KeyMapping.Category category) {
        protectKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.riftkingextras.protect_item", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        recipeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.riftkingextras.recipe_lookup", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        ClientTickEvents.START_CLIENT_TICK.register(QolPack::startTick);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            try {
                tick(mc);
            } catch (RuntimeException ignored) {
            }
        });
        WorldDraw.register(f -> {
            for (double[] b : BOXES) f.box(b[0], b[1], b[2], b[3], b[4], b[5], (int) (long) b[6], true);
            if (c().qPlotBorders && SkyBlockState.inGarden) plotBorders(f);
        });
        ClientReceiveMessageEvents.ALLOW_GAME.register((m, overlay) -> {
            try {
                return allow(m, overlay);
            } catch (RuntimeException e) {
                return true;
            }
        });
        ClientReceiveMessageEvents.MODIFY_GAME.register((m, overlay) -> {
            if (overlay || !c().qCmdTooltip) return m;
            try {
                return commandTips(m);
            } catch (RuntimeException e) {
                return m;
            }
        });
        ClientReceiveMessageEvents.GAME.register((m, overlay) -> {
            try {
                if (overlay) actionBar(m.getString());
                else chat(m.getString().replaceAll("§.", ""));
            } catch (RuntimeException ignored) {
            }
        });
        ClientSendMessageEvents.ALLOW_COMMAND.register(QolPack::allowCommand);
        UseItemCallback.EVENT.register((player, level, hand) -> {
            if (!level.isClientSide() || !c().qHuntaxeLock) return InteractionResult.PASS;
            ItemStack st = player.getItemInHand(hand);
            if (st.getHoverName().getString().contains("Huntaxe")) {
                long now = System.currentTimeMillis();
                if (now - lastHuntaxe > 400) {
                    lastHuntaxe = now;
                    Titles.show("huntaxe", "Right click again to open", 0xFFAAAAAA, 900, false);
                    return InteractionResult.FAIL;
                }
                lastHuntaxe = 0;
            }
            return InteractionResult.PASS;
        });
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof AbstractContainerScreen<?> cs)) return;
            ScreenKeyboardEvents.allowKeyPress(screen).register((scr, key) -> {
                try {
                    return screenKey(cs, key);
                } catch (RuntimeException e) {
                    return true;
                }
            });
            ScreenMouseEvents.allowMouseClick(screen).register((scr, event) -> {
                try {
                    return screenClick(cs, event.x(), event.y());
                } catch (RuntimeException e) {
                    return true;
                }
            });
            ScreenEvents.afterExtract(screen).register((scr, g) -> { int mx = g.mouseX(); int my = g.mouseY(); float d = g.partialTicks();
                try {
                    screenDraw(cs, g);
                } catch (RuntimeException ignored) {
                }
            });
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            for (String root : new String[]{"mc", "rke"}) {
                dispatcher.register(ClientCommands.literal(root)
                        .then(listCommand("block", c().qBlocked, "player"))
                        .then(listCommand("sound", c().qSounds, "sound id part")
                                .then(ClientCommands.literal("recent").executes(ctx -> {
                                    say("Last sounds: " + (RECENT_SOUNDS.isEmpty() ? "none" : String.join(", ", RECENT_SOUNDS)));
                                    return 1;
                                })))
                        .then(ClientCommands.literal("chatrule")
                                .then(ClientCommands.literal("add").then(ClientCommands.argument("action", StringArgumentType.word())
                                        .suggests((x, b) -> {
                                            for (String a : new String[]{"hide", "title", "sound", "highlight"}) b.suggest(a);
                                            return b.buildFuture();
                                        })
                                        .then(ClientCommands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
                                            String a = StringArgumentType.getString(ctx, "action").toLowerCase(Locale.ROOT);
                                            if (!Set.of("hide", "title", "sound", "highlight").contains(a)) {
                                                say("Action must be hide, title, sound or highlight.");
                                                return 0;
                                            }
                                            c().qRules.add(a + "|" + StringArgumentType.getString(ctx, "text"));
                                            FunConfig.save();
                                            say("Rule added: " + a + " when a message contains \"" + StringArgumentType.getString(ctx, "text") + "\"");
                                            return 1;
                                        }))))
                                .then(ClientCommands.literal("remove").then(ClientCommands.argument("number", StringArgumentType.word()).executes(ctx -> {
                                    try {
                                        int n = Integer.parseInt(StringArgumentType.getString(ctx, "number"));
                                        say("Removed: " + c().qRules.remove(n - 1));
                                        FunConfig.save();
                                    } catch (RuntimeException e) {
                                        say("No rule with that number.");
                                    }
                                    return 1;
                                })))
                                .then(ClientCommands.literal("list").executes(ctx -> {
                                    if (c().qRules.isEmpty()) say("No chat rules. /mc chatrule add <hide|title|sound|highlight> <text>");
                                    for (int i = 0; i < c().qRules.size(); i++) say((i + 1) + ". " + c().qRules.get(i).replaceFirst("\\|", " when it contains: "));
                                    return 1;
                                })))
                        .then(ClientCommands.literal("shortcut")
                                .then(ClientCommands.literal("add").then(ClientCommands.argument("alias", StringArgumentType.word())
                                        .then(ClientCommands.argument("command", StringArgumentType.greedyString()).executes(ctx -> {
                                            String a = StringArgumentType.getString(ctx, "alias").toLowerCase(Locale.ROOT).replace("/", "");
                                            String cmd = StringArgumentType.getString(ctx, "command").replaceFirst("^/", "");
                                            c().qShortcutMap.put(a, cmd);
                                            FunConfig.save();
                                            say("/" + a + " now runs /" + cmd);
                                            return 1;
                                        }))))
                                .then(ClientCommands.literal("remove").then(ClientCommands.argument("alias", StringArgumentType.word()).executes(ctx -> {
                                    String a = StringArgumentType.getString(ctx, "alias").toLowerCase(Locale.ROOT).replace("/", "");
                                    say(c().qShortcutMap.remove(a) != null ? "Removed /" + a : "No shortcut /" + a);
                                    FunConfig.save();
                                    return 1;
                                })))
                                .then(ClientCommands.literal("list").executes(ctx -> {
                                    if (c().qShortcutMap.isEmpty()) say("No shortcuts. /mc shortcut add <alias> <command>");
                                    for (Map.Entry<String, String> e : c().qShortcutMap.entrySet()) say("/" + e.getKey() + " -> /" + e.getValue());
                                    return 1;
                                })))
                        .then(ClientCommands.literal("shards").executes(ctx -> {
                            if (SHARDS.isEmpty()) say("No shards caught this session.");
                            for (Map.Entry<String, Integer> e : SHARDS.entrySet()) say(e.getKey() + ": " + e.getValue());
                            return 1;
                        })));
            }
        });
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource> listCommand(
            String name, List<String> list, String what) {
        return ClientCommands.literal(name)
                .then(ClientCommands.literal("add").then(ClientCommands.argument("value", StringArgumentType.greedyString()).executes(ctx -> {
                    String v = StringArgumentType.getString(ctx, "value").trim();
                    if (!list.contains(v)) list.add(v);
                    FunConfig.save();
                    say("Added " + v);
                    return 1;
                })))
                .then(ClientCommands.literal("remove").then(ClientCommands.argument("value", StringArgumentType.greedyString()).executes(ctx -> {
                    String v = StringArgumentType.getString(ctx, "value").trim();
                    say(list.removeIf(x -> x.equalsIgnoreCase(v)) ? "Removed " + v : v + " is not on the list");
                    FunConfig.save();
                    return 1;
                })))
                .then(ClientCommands.literal("list").executes(ctx -> {
                    say(list.isEmpty() ? "The list is empty. /mc " + name + " add <" + what + ">" : String.join(", ", list));
                    return 1;
                }));
    }

    private static void say(String s) {
        ChatOut.send(Component.literal("§a[Melon] §7" + s));
    }

    // ------------------------------------------------------------------ ticks

    private static Double oldGamma = null;
    private static long lastHuntaxe = 0;

    private static void startTick(Minecraft mc) {
        if (mc.player == null) return;
        // item protection: no dropping a protected held item
        if (c().qProtect && mc.gui.screen() == null && isProtected(mc.player.getMainHandItem())) {
            boolean blocked = false;
            while (mc.options.keyDrop.consumeClick()) blocked = true;
            if (blocked) Titles.show("protect", "This item is protected", 0xFFFF5555, 1200, false);
        }
        if (protectKey != null && mc.gui.screen() == null) {
            while (protectKey.consumeClick()) toggleProtect(mc.player.getMainHandItem());
        }
    }

    @SuppressWarnings("unchecked")
    private static void setGamma(Minecraft mc, double v) {
        try {
            OptionInstance<Double> opt = mc.options.gamma();
            Field f = OptionInstance.class.getDeclaredField("value");
            f.setAccessible(true);
            f.set(opt, v);
        } catch (Exception ignored) {
        }
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            BOXES.clear();
            return;
        }
        ticks++;
        // fullbright
        if (c().qFullbright) {
            if (oldGamma == null) oldGamma = mc.options.gamma().get();
            if (mc.options.gamma().get() < 15) setGamma(mc, 16.0);
        } else if (oldGamma != null) {
            setGamma(mc, oldGamma);
            oldGamma = null;
        }
        // auto sprint
        if (c().qAutoSprint && mc.options.keyUp.isDown() && !mc.player.isShiftKeyDown() && !mc.player.isUsingItem()) mc.options.keySprint.setDown(true);
        // no front camera
        if (c().qNoFront && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) mc.options.setCameraType(CameraType.FIRST_PERSON);
        if (!SkyBlockState.onSkyBlock) {
            BOXES.clear();
            return;
        }
        if (ticks % 4 == 0) scanEntities(mc);
        if (c().qDupeClass && ticks % 40 == 0) dupeClass(mc);
    }

    // ------------------------------------------------------------------ entities

    private static final Set<String> DUNGEON_MINI = Set.of("Lost Adventurer", "Frozen Adventurer", "Shadow Assassin", "Angry Archaeologist", "King Midas");
    private static final Set<String> SLAYER_MINI = Set.of("Revenant Sycophant", "Revenant Champion", "Deformed Revenant", "Atoned Champion",
            "Atoned Revenant", "Tarantula Vermin", "Tarantula Beast", "Mutant Tarantula", "Pack Enforcer", "Sven Follower", "Sven Alpha",
            "Voidling Devotee", "Voidling Radical", "Voidcrazed Maniac", "Flare Demon", "Kindleheart Demon", "Burningsoul Demon");
    private static final Set<String> RARE_SEA = Set.of("Lord Jawbus", "Thunder", "Water Hydra", "Sea Emperor", "The Loch Emperor", "Grim Reaper",
            "Phantom Fisher", "Great White Shark", "Yeti", "Reindrake", "Plhlegblast", "Abyssal Miner", "Wiki Tiki", "Titanoboa", "Ragnarok",
            "Fiery Scuttler", "Alligator", "Blue Ringed Octopus");
    private static final Set<String> HUNT = Set.of("Cinderbat", "Invisibug");
    private static final Pattern DAMAGE = Pattern.compile("^[✧✯⚔❤♞☄✷ﬗ❂♨☬❈☂☠ ]*[\\d,.]+[kKmM]?[✧✯⚔❤♞☄✷ﬗ❂♨☬❈☂☠ ]*$");
    private static final Pattern PILLAR = Pattern.compile("(\\d+)s\\s+(\\d+) hits?");
    private static final Set<String> SEEN_KEYS = new HashSet<>();

    private static LivingEntity below(Minecraft mc, ArmorStand tag) {
        AABB area = new AABB(tag.getX() - 1, tag.getY() - 4, tag.getZ() - 1, tag.getX() + 1, tag.getY(), tag.getZ() + 1);
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, area, x -> !(x instanceof ArmorStand) && x != mc.player && x.isAlive())) {
            double d = e.distanceToSqr(tag);
            if (d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    private static void box(LivingEntity e, int color) {
        AABB b = e.getBoundingBox();
        BOXES.add(new double[]{b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, color});
    }

    private static void scanEntities(Minecraft mc) {
        BOXES.clear();
        boolean dungeon = DungeonScore.inDungeon();
        boolean pillarShown = false;
        for (ArmorStand a : mc.level.getEntitiesOfClass(ArmorStand.class, mc.player.getBoundingBox().inflate(48), ArmorStand::hasCustomName)) {
            String n = a.getName().getString().replaceAll("§.", "");
            if (c().qNoDamage && DAMAGE.matcher(n).matches() && a.isCustomNameVisible()) a.setCustomNameVisible(false);
            if (dungeon && c().qDungeonMini && containsAny(n, DUNGEON_MINI)) {
                LivingEntity e = below(mc, a);
                if (e != null) box(e, 0x5038D6FF);
            } else if (c().qSlayerMini && containsAny(n, SLAYER_MINI)) {
                LivingEntity e = below(mc, a);
                if (e != null) box(e, 0x50FF8C2A);
            } else if (c().qRareSea && containsAny(n, RARE_SEA)) {
                LivingEntity e = below(mc, a);
                if (e != null) box(e, 0x50FFD24A);
            } else if (c().qHuntHighlight && containsAny(n, HUNT)) {
                LivingEntity e = below(mc, a);
                if (e != null) box(e, 0x50B266FF);
                else BOXES.add(new double[]{a.getX() - 0.4, a.getY() - 1.2, a.getZ() - 0.4, a.getX() + 0.4, a.getY(), a.getZ() + 0.4, 0x50B266FF});
            } else if (c().qChalice && n.contains("Blood Ichor")) {
                BOXES.add(new double[]{a.getX() - 0.5, a.getY() - 0.5, a.getZ() - 0.5, a.getX() + 0.5, a.getY() + 1.5, a.getZ() + 0.5, 0x60FF2020});
            } else if (dungeon && c().qSpiritBow && n.contains("Spirit Bow")) {
                BOXES.add(new double[]{a.getX() - 0.5, a.getY() - 0.5, a.getZ() - 0.5, a.getX() + 0.5, a.getY() + 1.5, a.getZ() + 0.5, 0x6050FF50});
            }
            if (dungeon && c().qKeyAlert && (n.contains("Wither Key") || n.contains("Blood Key")) && SEEN_KEYS.add(a.getUUID().toString()))
                Titles.show("dkey", n.contains("Blood") ? "BLOOD KEY dropped!" : "WITHER KEY dropped!", n.contains("Blood") ? 0xFFFF5555 : 0xFF8C8C8C, 2500, true);
            if (c().qPillar && !pillarShown && SlayerHelper.fighting()) {
                Matcher m = PILLAR.matcher(n);
                if (m.find() && a.distanceTo(mc.player) < 25) {
                    pillarShown = true;
                    Titles.show("pillar", "Pillar: " + m.group(1) + "s  " + m.group(2) + " hits", 0xFFFFAA00, 400, false);
                }
            }
        }
        if (dungeon && c().qSecretBats) {
            for (Bat b : mc.level.getEntitiesOfClass(Bat.class, mc.player.getBoundingBox().inflate(40), Bat::isAlive)) box(b, 0x5050FF50);
        }
        if (c().qKuudraBox && CrimsonHelpers.inKuudra()) {
            for (LivingEntity m : mc.level.getEntitiesOfClass(LivingEntity.class, mc.player.getBoundingBox().inflate(80),
                    x -> x.isAlive() && net.minecraft.world.entity.EntityType.getKey(x.getType()).getPath().equals("magma_cube") && x.getBbWidth() >= 8)) box(m, 0x40FF5050);
        }
        if (!dungeon) SEEN_KEYS.clear();
    }

    private static boolean containsAny(String n, Set<String> names) {
        for (String s : names) if (n.contains(s)) return true;
        return false;
    }

    // ------------------------------------------------------------------ dungeons: duplicate classes

    private static final Pattern CLASS = Pattern.compile("\\((Mage|Berserk|Archer|Tank|Healer)\\b");
    private static String lastDupe = "";

    private static void dupeClass(Minecraft mc) {
        if (!DungeonScore.inDungeon() || mc.getConnection() == null) {
            lastDupe = "";
            return;
        }
        Map<String, Integer> count = new LinkedHashMap<>();
        for (var info : mc.getConnection().getListedOnlinePlayers()) {
            Component dn = info.getTabListDisplayName();
            if (dn == null) continue;
            Matcher m = CLASS.matcher(dn.getString());
            if (m.find()) count.merge(m.group(1), 1, Integer::sum);
        }
        List<String> dupes = new ArrayList<>();
        for (Map.Entry<String, Integer> e : count.entrySet()) if (e.getValue() > 1) dupes.add(e.getValue() + "x " + e.getKey());
        String d = String.join(", ", dupes);
        if (!d.isEmpty() && !d.equals(lastDupe)) Titles.show("dupeclass", "Duplicate class: " + d, 0xFFFFAA00, 3500, true);
        lastDupe = d;
    }

    // ------------------------------------------------------------------ chat

    private static final Pattern SHARD = Pattern.compile("(?:You caught|LOOT SHARE You received|You received|caught) (?:an? )?(?:x(\\d+) )?(.+? Shard)");
    static final Map<String, Integer> SHARDS = new LinkedHashMap<>();
    private static long questStart = 0;
    private static final Map<String, Long> TIMERS = new LinkedHashMap<>(); // name -> ends at

    private static boolean allow(Component m, boolean overlay) {
        if (overlay) return true;
        String plain = m.getString().replaceAll("§.", "");
        if (c().qAttune && (plain.startsWith("Strike using the ") || plain.contains("attunement on your dagger") || plain.startsWith("Your hit was reduced by Hellion Shield"))) return false;
        if (c().qBlockList && !c().qBlocked.isEmpty()) {
            for (String b : c().qBlocked) {
                if (Pattern.compile("(^|[\\s>\\]])" + Pattern.quote(b) + "(\\s?\\[[^\\]]*\\])?:", Pattern.CASE_INSENSITIVE).matcher(plain).find()) return false;
            }
        }
        if (c().qChatRules) {
            for (String r : c().qRules) {
                int i = r.indexOf('|');
                if (i < 0) continue;
                String action = r.substring(0, i), text = r.substring(i + 1);
                if (text.isEmpty() || !plain.toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT))) continue;
                switch (action) {
                    case "hide" -> {
                        return false;
                    }
                    case "title" -> Titles.show("rule", plain.length() > 60 ? plain.substring(0, 60) + "..." : plain, 0xFFFFFF55, 2500, true);
                    case "sound" -> Minecraft.getInstance().getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 1.2f, 1f));
                    default -> {
                    }
                }
            }
        }
        return true;
    }

    private static void chat(String plain) {
        // dungeon keys
        if (c().qKeyAlert) {
            if (plain.contains("has obtained Wither Key") || plain.contains("A Wither Key was picked up")) Titles.show("dkey", "Wither Key picked up", 0xFF8C8C8C, 2000, true);
            else if (plain.contains("has obtained Blood Key") || plain.contains("A Blood Key was picked up")) Titles.show("dkey", "Blood Key picked up", 0xFFFF5555, 2000, true);
        }
        // mask / pet timers
        if (plain.contains("Bonzo's Mask saved your life")) TIMERS.put("Bonzo's Mask", System.currentTimeMillis() + 180_000);
        if (plain.contains("Spirit Mask saved your life")) TIMERS.put("Spirit Mask", System.currentTimeMillis() + 30_000);
        if (plain.contains("Phoenix Pet saved you")) TIMERS.put("Phoenix", System.currentTimeMillis() + 60_000);
        if (plain.contains("Fresh Tools Perk bonus doubles your building speed")) TIMERS.put("Fresh Tools", System.currentTimeMillis() + 10_000);
        // slayer spawn time
        if (plain.contains("SLAYER QUEST STARTED")) questStart = System.currentTimeMillis();
        if (c().qSpawnTimer && questStart > 0 && (plain.contains("SLAYER BOSS HAS SPAWNED") || plain.contains("Your Slayer Boss has spawned"))) {
            double s = (System.currentTimeMillis() - questStart) / 1000.0;
            say(String.format(Locale.ROOT, "Boss spawned after %.1fs", s));
            questStart = 0;
        }
        // shards
        if (c().qShards) {
            Matcher m = SHARD.matcher(plain);
            if (m.find()) SHARDS.merge(m.group(2).trim(), m.group(1) == null ? 1 : Integer.parseInt(m.group(1)), Integer::sum);
        }
    }

    private static final Pattern SECRETS = Pattern.compile("(\\d+)/(\\d+) Secrets");
    private static int lastSecrets = -1;

    private static void actionBar(String text) {
        if (!c().qSecretChime || !DungeonScore.inDungeon()) {
            lastSecrets = -1;
            return;
        }
        Matcher m = SECRETS.matcher(text.replaceAll("§.", ""));
        if (!m.find()) return;
        int n = Integer.parseInt(m.group(1));
        if (lastSecrets >= 0 && n > lastSecrets)
            Minecraft.getInstance().getSoundManager().play(de.example.riftkingextras.compat.Sounds.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6f, 1f));
        lastSecrets = n;
    }

    private static boolean allowCommand(String command) {
        if (!c().qShortcuts || c().qShortcutMap.isEmpty()) return true;
        String[] parts = command.split(" ", 2);
        String target = c().qShortcutMap.get(parts[0].toLowerCase(Locale.ROOT));
        if (target == null || target.split(" ")[0].equalsIgnoreCase(parts[0])) return true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return true;
        mc.getConnection().sendCommand(target + (parts.length > 1 ? " " + parts[1] : ""));
        return false;
    }

    /** Adds "Runs: /command" to the hover text of clickable chat parts. */
    private static Component commandTips(Component c) {
        if (!hasCommand(c)) return c;
        MutableComponent m = MutableComponent.create(c.getContents()).setStyle(tipStyle(c.getStyle()));
        for (Component s : c.getSiblings()) m.append(commandTips(s));
        return m;
    }

    private static boolean hasCommand(Component c) {
        ClickEvent ce = c.getStyle().getClickEvent();
        if (ce instanceof ClickEvent.RunCommand || ce instanceof ClickEvent.SuggestCommand) return true;
        for (Component s : c.getSiblings()) if (hasCommand(s)) return true;
        return false;
    }

    private static Style tipStyle(Style st) {
        ClickEvent ce = st.getClickEvent();
        String cmd = ce instanceof ClickEvent.RunCommand rc ? rc.command() : ce instanceof ClickEvent.SuggestCommand sc ? sc.command() : null;
        if (cmd == null) return st;
        if (!cmd.startsWith("/")) cmd = "/" + cmd;
        String verb = ce instanceof ClickEvent.RunCommand ? "Runs" : "Suggests";
        HoverEvent he = st.getHoverEvent();
        MutableComponent text = he instanceof HoverEvent.ShowText s ? s.value().copy().append(Component.literal("\n§8" + verb + ": " + cmd))
                : Component.literal("§7" + verb + ": §f" + cmd);
        return st.withHoverEvent(new HoverEvent.ShowText(text));
    }

    // ------------------------------------------------------------------ item protection

    private static String protectId(ItemStack st) {
        if (st == null || st.isEmpty()) return null;
        CustomData cd = st.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return null;
        String uuid = cd.copyTag().getStringOr("uuid", "");
        return uuid.isEmpty() ? null : uuid;
    }

    static boolean isProtected(ItemStack st) {
        String id = protectId(st);
        return id != null && c().qProtected.contains(id);
    }

    private static void toggleProtect(ItemStack st) {
        String id = protectId(st);
        if (id == null) {
            Titles.show("protect", "This item can't be protected (no unique id)", 0xFFAAAAAA, 1500, false);
            return;
        }
        boolean now = !c().qProtected.remove(id);
        if (now) c().qProtected.add(id);
        FunConfig.save();
        Titles.show("protect", now ? "Item protected" : "Item no longer protected", now ? 0xFF55FF55 : 0xFFFFAA55, 1500, true);
    }

    // ------------------------------------------------------------------ container screens

    private static Slot hovered(AbstractContainerScreen<?> cs) {
        Minecraft mc = Minecraft.getInstance();
        double mx = de.example.riftkingextras.compat.Input.cursorX() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
        double my = de.example.riftkingextras.compat.Input.cursorY() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getScreenHeight();
        return slotAt(cs, mx, my);
    }

    private static Slot slotAt(AbstractContainerScreen<?> cs, double mx, double my) {
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
        int left = acc.riftkingextras$leftPos(), top = acc.riftkingextras$topPos();
        for (Slot s : cs.getMenu().slots) {
            int x = left + s.x, y = top + s.y;
            if (mx >= x - 1 && mx < x + 17 && my >= y - 1 && my < y + 17) return s;
        }
        return null;
    }

    private static Slot named(AbstractContainerScreen<?> cs, String... names) {
        for (Slot s : cs.getMenu().slots) {
            if (s.container instanceof net.minecraft.world.entity.player.Inventory) continue;
            String n = s.getItem().getHoverName().getString().replaceAll("§.", "").trim();
            for (String want : names) if (n.equalsIgnoreCase(want)) return s;
        }
        return null;
    }

    private static boolean shopLike(AbstractContainerScreen<?> cs) {
        String t = cs.getTitle().getString().toLowerCase(Locale.ROOT);
        if (t.contains("salvage") || t.contains("trades") || t.contains("sell")) return true;
        return named(cs, "Sell Item", "Buyback") != null;
    }

    private static boolean screenKey(AbstractContainerScreen<?> cs, KeyEvent key) {
        Minecraft mc = Minecraft.getInstance();
        if (!SkyBlockState.onSkyBlock) return true;
        Slot hov = hovered(cs);
        if (protectKey != null && protectKey.matches(key) && hov != null && !hov.getItem().isEmpty()) {
            toggleProtect(hov.getItem());
            return false;
        }
        if (c().qRecipeKey && recipeKey != null && recipeKey.matches(key) && hov != null && !hov.getItem().isEmpty()) {
            String name = hov.getItem().getHoverName().getString().replaceAll("§.", "").trim();
            mc.gui.setScreen(new ItemListScreen(cs, name));
            return false;
        }
        if (c().qProtect && hov != null && mc.options.keyDrop.matches(key) && isProtected(hov.getItem())) {
            Titles.show("protect", "This item is protected", 0xFFFF5555, 1200, false);
            return false;
        }
        String title = cs.getTitle().getString();
        if (c().qWardrobeKeys && title.startsWith("Wardrobe")) {
            for (int i = 0; i < 9; i++) {
                if (mc.options.keyHotbarSlots[i].matches(key)) {
                    List<Slot> slots = cs.getMenu().slots;
                    if (36 + i < slots.size()) DirectSlotClicks.send(cs, slots.get(36 + i), 36 + i, 0, ContainerInput.PICKUP);
                    return false;
                }
            }
        }
        if (c().qGuiKeys) {
            Slot target = null;
            if (key.key() == InputConstants.KEY_RIGHT) target = named(cs, "Next Page", "Next");
            else if (key.key() == InputConstants.KEY_LEFT) target = named(cs, "Previous Page", "Previous");
            if (target != null) {
                DirectSlotClicks.send(cs, target, target.index, 0, ContainerInput.PICKUP);
                return false;
            }
        }
        if (c().qQuickClose && DungeonScore.inDungeon() && (title.equals("Chest") || title.equals("Large Chest") || title.contains("Secret"))
                && (mc.options.keyUp.matches(key) || mc.options.keyDown.matches(key) || mc.options.keyLeft.matches(key) || mc.options.keyRight.matches(key))) {
            cs.onClose();
            return false;
        }
        return true;
    }

    private static boolean screenClick(AbstractContainerScreen<?> cs, double mx, double my) {
        if (!c().qProtect || !SkyBlockState.onSkyBlock) return true;
        Slot s = slotAt(cs, mx, my);
        if (s == null || !isProtected(s.getItem())) return true;
        if (shopLike(cs)) {
            Titles.show("protect", "Protected item - not sold or salvaged", 0xFFFF5555, 1500, true);
            return false;
        }
        return true;
    }

    private static void screenDraw(AbstractContainerScreen<?> cs, GuiGraphicsExtractor g) {
        if (!SkyBlockState.onSkyBlock) return;
        AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) cs;
        int left = acc.riftkingextras$leftPos(), top = acc.riftkingextras$topPos();
        boolean pets = c().qPetHighlight && cs.getTitle().getString().startsWith("Pets");
        for (Slot s : cs.getMenu().slots) {
            ItemStack st = s.getItem();
            if (st.isEmpty()) continue;
            int x = left + s.x, y = top + s.y;
            if (c().qProtect && isProtected(st)) {
                g.fill(x, y + 13, x + 3, y + 16, 0xFFFFAA00);
                g.fill(x, y + 15, x + 16, y + 16, 0x80FFAA00);
            }
            if (pets && !(s.container instanceof net.minecraft.world.entity.player.Inventory)) {
                ItemLore lore = st.get(DataComponents.LORE);
                if (lore != null) {
                    for (Component l : lore.lines()) {
                        if (l.getString().contains("Click to despawn")) {
                            TrackerHud.border(g, x - 1, y - 1, x + 17, y + 17, 0xFF55FF55);
                            g.fill(x, y, x + 16, y + 16, 0x3055FF55);
                            break;
                        }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ HUD: timers and shards

    /** Mask / pet / Fresh Tools timers and the shards of this session, in a corner. Returns the height used. */
    static int render(GuiGraphicsExtractor g, Minecraft mc, int[] used) {
        List<String> lines = new ArrayList<>();
        long now = System.currentTimeMillis();
        if (c().qMaskTimers || c().qFreshTimer) {
            TIMERS.entrySet().removeIf(e -> e.getValue() < now);
            for (Map.Entry<String, Long> e : TIMERS.entrySet()) {
                boolean fresh = e.getKey().equals("Fresh Tools");
                if (fresh ? !c().qFreshTimer : !c().qMaskTimers) continue;
                long s = (e.getValue() - now + 999) / 1000;
                lines.add("§f" + e.getKey() + ": §e" + (s >= 60 ? s / 60 + ":" + String.format(Locale.ROOT, "%02d", s % 60) : s + "s"));
            }
        }
        if (c().qShards && !SHARDS.isEmpty() && SkyBlockState.onSkyBlock) {
            lines.add("§dShards this session");
            int k = 0;
            for (Map.Entry<String, Integer> e : SHARDS.entrySet()) {
                if (k++ >= 5) break;
                lines.add("§7" + e.getKey() + " §fx" + e.getValue());
            }
        }
        if (lines.isEmpty()) return 0;
        int w = 0;
        for (String l : lines) w = Math.max(w, mc.font.width(l));
        int h = lines.size() * 10 + 6;
        int corner = Math.max(0, Math.min(3, c().qTimersCorner));
        int[] p = FunHud.corner(g, corner, w + 8, h, used[corner]);
        ClientSettingsScreen.fillRound(g, p[0], p[1], p[0] + w + 8, p[1] + h, 3, 0x90101519);
        for (int i = 0; i < lines.size(); i++) g.text(mc.font, lines.get(i), p[0] + 4, p[1] + 4 + i * 10, 0xFFFFFFFF, true);
        used[corner] += h + 4;
        return h;
    }

    // ------------------------------------------------------------------ garden plot borders

    private static void plotBorders(WorldDraw.Frame f) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        // plots are 96 x 96, the barn plot is centred on 0,0
        int px = (int) Math.floor((mc.player.getX() + 48) / 96.0), pz = (int) Math.floor((mc.player.getZ() + 48) / 96.0);
        double x0 = px * 96 - 48, z0 = pz * 96 - 48, x1 = x0 + 96, z1 = z0 + 96;
        double y0 = mc.player.getY() - 2, y1 = mc.player.getY() + 6;
        int col = 0x3055FF88;
        f.box(x0 - 0.03, y0, z0, x0 + 0.03, y1, z1, col, false);
        f.box(x1 - 0.03, y0, z0, x1 + 0.03, y1, z1, col, false);
        f.box(x0, y0, z0 - 0.03, x1, y1, z0 + 0.03, col, false);
        f.box(x0, y0, z1 - 0.03, x1, y1, z1 + 0.03, col, false);
    }

    // ------------------------------------------------------------------ sounds (from the mixin)

    static final Deque<String> RECENT_SOUNDS = new ArrayDeque<>();

    /** True if this sound should not play (sound blocker). Also remembers the last sounds for /mc sound recent. */
    public static boolean blockSound(String id) {
        if (id == null) return false;
        synchronized (RECENT_SOUNDS) {
            if (!id.equals(RECENT_SOUNDS.peekFirst())) {
                RECENT_SOUNDS.addFirst(id);
                while (RECENT_SOUNDS.size() > 15) RECENT_SOUNDS.removeLast();
            }
        }
        if (!c().qSoundBlock || c().qSounds.isEmpty()) return false;
        for (String s : c().qSounds) if (!s.isEmpty() && id.contains(s)) return true;
        return false;
    }

    public static boolean scrollLock() {
        return c().qScrollLock;
    }
}
