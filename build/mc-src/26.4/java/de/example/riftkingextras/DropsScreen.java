package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Your drop book: every rare drop you had, how often, when the last one was and what it was worth. */
public class DropsScreen extends Screen {
    private final Screen parent;
    private float scroll = 0;

    public DropsScreen(Screen parent) {
        super(Component.literal("Drops"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        int pw = Math.min(this.width - 24, 460), ph = Math.min(this.height - 24, 340);
        int px = (this.width - pw) / 2, py = (this.height - ph) / 2;
        int accent = Theme.accent();
        ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xC005080A);
        ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(px + 14, py + 11);
        pose.scale(1.4f, 1.4f);
        g.text(this.font, "DROPS", 0, 0, 0xFFFFFFFF, true);
        pose.popMatrix();
        Drops.Data d = Drops.data();
        String sum = d.total + " drops" + (d.totalValue > 0 ? " - " + TrackerHud.fmt(Math.round(d.totalValue)) + " coins" : "");
        g.text(this.font, sum, px + pw - 12 - this.font.width(sum), py + 14, accent, false);

        List<Drops.ItemStat> items = new ArrayList<>(d.items.values());
        items.sort(Comparator.comparingLong((Drops.ItemStat s) -> s.last).reversed());
        int top = py + 34, bottom = py + ph - 10;
        g.enableScissor(px + 4, top, px + pw - 4, bottom);
        int y = top + 2 - Math.round(scroll);
        if (items.isEmpty()) {
            String e = "No rare drops yet. /mc drops test shows what a reveal looks like.";
            g.text(this.font, e, px + pw / 2 - this.font.width(e) / 2, top + 20, 0xFF8A949B, false);
        }
        long now = System.currentTimeMillis();
        for (Drops.ItemStat s : items) {
            ClientSettingsScreen.fillRound(g, px + 12, y, px + pw - 12, y + 22, 5, 0x18FFFFFF);
            g.fill(px + 16, y + 5, px + 19, y + 17, s.color);
            g.text(this.font, s.name, px + 25, y + 4, s.color, true);
            pose.pushMatrix();
            pose.translate(px + 25, y + 14);
            pose.scale(0.75f, 0.75f);
            g.text(this.font, "last one " + Drops.ago(now - s.last) + " ago" + (s.bestPrice > 0 ? " - up to " + TrackerHud.fmt(Math.round(s.bestPrice)) + " coins" : ""), 0, 0, 0xFF8A949B, false);
            pose.popMatrix();
            String c = "x" + s.count;
            g.text(this.font, c, px + pw - 20 - this.font.width(c), y + 7, accent, true);
            y += 26;
        }
        int contentH = y + Math.round(scroll) - top;
        g.disableScissor();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentH - (bottom - top))));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= (float) dy * 20;
        return true;
    }
}
