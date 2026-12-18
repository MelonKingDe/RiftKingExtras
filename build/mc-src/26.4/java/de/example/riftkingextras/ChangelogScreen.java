package de.example.riftkingextras;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** What's new in MelonClient (/mc changelog); after an update a chat line points here once. */
public class ChangelogScreen extends Screen {
    private final Screen parent;
    private final List<String> raw = new ArrayList<>();
    private float scroll = 0;

    public ChangelogScreen(Screen parent) {
        super(Component.literal("Changelog"));
        this.parent = parent;
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "changelog.txt"));
            if (res.isPresent()) try (BufferedReader r = new BufferedReader(new InputStreamReader(res.get().open(), StandardCharsets.UTF_8))) {
                String l;
                while ((l = r.readLine()) != null) raw.add(l);
            }
        } catch (Exception ignored) {
        }
        if (raw.isEmpty()) raw.add("No changelog found.");
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    static String version() {
        return FabricLoader.getInstance().getModContainer(RiftKingExtrasClient.MOD_ID).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
    }

    private static int ticks = 0;

    /** Once after an update: a chat line that opens the changelog. */
    static void tick(Minecraft mc) {
        if (mc.player == null || ++ticks % 100 != 0 || !SkyBlockState.onSkyBlock) return;
        String v = version();
        if (v.equals(MiscConfig.lastSeenVersion)) return;
        boolean first = MiscConfig.lastSeenVersion.isEmpty();
        MiscConfig.lastSeenVersion = v;
        MiscConfig.save();
        if (first) return;
        ChatOut.send(Component.literal("§a[Melon] §7MelonClient was updated to §f" + v + "§7. ")
                .append(Component.literal("§a[What's new?]").withStyle(st -> st.withClickEvent(new net.minecraft.network.chat.ClickEvent.RunCommand("/mc changelog")))));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        Font font = this.font;
        int pw = Math.min(this.width - 20, 420), ph = this.height - 30;
        int px = (this.width - pw) / 2, py = 15;
        int accent = Theme.accent();
        ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xE005080A);
        ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);
        g.text(font, "WHAT'S NEW", px + 12, py + 9, accent, false);
        String v = "MelonClient " + version();
        g.text(font, v, px + pw - 12 - font.width(v), py + 9, 0xFF8A949B, false);
        int top = py + 24, bottom = py + ph - 8;
        g.enableScissor(px + 4, top, px + pw - 4, bottom);
        int y = top + 2 - Math.round(scroll);
        for (String l : raw) {
            if (l.startsWith("## ")) {
                y += 4;
                g.text(font, l.substring(3), px + 12, y, accent, true);
                y += 12;
                continue;
            }
            boolean bullet = l.startsWith("- ");
            String text = bullet ? l.substring(2) : l;
            List<FormattedCharSequence> wrapped = font.split(Component.literal(text), pw - 36);
            for (int i = 0; i < wrapped.size(); i++) {
                if (bullet && i == 0) g.text(font, "•", px + 14, y, accent, false);
                g.text(font, wrapped.get(i), px + 22, y, 0xFFD8DEE4, false);
                y += 10;
            }
        }
        g.disableScissor();
        int contentH = y + Math.round(scroll) - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentH - (bottom - top))));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= (float) dy * 24;
        return true;
    }
}
