package de.example.riftkingextras;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ways into the profile viewer: the /pv [name] [page] command, a [PV] button after party joins, Party Finder joins and
 * friend-list lines, and a key (default O) for the player you are looking at.
 */
final class PvLinks {
    private PvLinks() {}

    private static KeyMapping key;
    private static final Pattern[] JOINS = {
            Pattern.compile("^(?:\\[[^\\]]+\\] )?(\\w{3,16}) joined the party\\.$"),
            Pattern.compile("^Party Finder > (\\w{3,16}) joined the (?:dungeon|kuudra)? ?group!.*"),
            Pattern.compile("^Friend > (\\w{3,16}) joined\\.$"),
            Pattern.compile("^(?:\\[[^\\]]+\\] )?(\\w{3,16}) is (?:in |currently ).*"),
            Pattern.compile("^You have joined (?:\\[[^\\]]+\\] )?(\\w{3,16})'s? party!$")};

    static void open(String name, String page) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.gui.setScreen(new ProfileViewerScreen(null, name, ProfileViewerScreen.tabIndex(page))));
    }

    static void init(KeyMapping.Category category) {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.riftkingextras.pv_look", de.example.riftkingextras.compat.Input.KEYBOARD, InputConstants.KEY_O, category));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(ClientCommands.literal("pv")
                .executes(ctx -> { open(Minecraft.getInstance().getUser().getName(), null); return 1; })
                .then(ClientCommands.argument("player", StringArgumentType.word())
                        .suggests((c, b) -> { for (String h : FunConfig.c.pvHistory) b.suggest(h); return b.buildFuture(); })
                        .executes(ctx -> { open(StringArgumentType.getString(ctx, "player"), null); return 1; })
                        .then(ClientCommands.argument("page", StringArgumentType.greedyString())
                                .suggests((c, b) -> { for (String t : ProfileViewerScreen.TABS) b.suggest(t.toLowerCase(java.util.Locale.ROOT).replace(" ", "")); return b.buildFuture(); })
                                .executes(ctx -> { open(StringArgumentType.getString(ctx, "player"), StringArgumentType.getString(ctx, "page")); return 1; })))));
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (overlay || !FunConfig.c.pvLinks) return message;
            String plain = message.getString().replaceAll("§.", "").trim();
            for (Pattern p : JOINS) {
                Matcher m = p.matcher(plain);
                if (m.matches()) {
                    String n = m.group(1);
                    return message.copy().append(Component.literal(" §a[PV]").withStyle(s -> s.withClickEvent(new ClickEvent.RunCommand("/pv " + n))
                            .withHoverEvent(new HoverEvent.ShowText(Component.literal("Open " + n + "'s profile")))));
                }
            }
            return message;
        });
    }

    static void tick(Minecraft mc) {
        if (key == null) return;
        while (key.consumeClick()) {
            if (mc.player == null || mc.gui.screen() != null) continue;
            if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof Player p && p != mc.player)
                open(p.getName().getString(), null);
            else ChatOut.send(Component.literal("§a[Melon] §7Look at a player and press the key to open their profile."));
        }
    }
}
