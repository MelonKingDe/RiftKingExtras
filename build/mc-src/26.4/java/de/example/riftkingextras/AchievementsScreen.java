package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** The trophy wall: all MelonClient achievements, unlocked ones in green with the date, the others with progress. */
public class AchievementsScreen extends Screen {
    private final Screen parent;
    private float scroll = 0;
    private int contentH = 0;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy").withZone(ZoneId.systemDefault());

    public AchievementsScreen(Screen parent) {
        super(Component.literal("Achievements"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    private int[] frame() {
        int pw = Math.min(this.width - 24, 520), ph = Math.min(this.height - 24, 360);
        return new int[]{(this.width - pw) / 2, (this.height - ph) / 2, pw, ph};
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        int[] f = frame();
        int px = f[0], py = f[1], pw = f[2], ph = f[3];
        int accent = Theme.accent();
        ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xC005080A);
        ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);
        Achievements.drawTrophy(g, px + 12, py + 10, accent, true);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(px + 34, py + 11);
        pose.scale(1.4f, 1.4f);
        g.text(this.font, "ACHIEVEMENTS", 0, 0, 0xFFFFFFFF, true);
        pose.popMatrix();
        String count = Achievements.unlockedCount() + " / " + Achievements.ALL.size();
        g.text(this.font, count, px + pw - 12 - this.font.width(count), py + 14, accent, false);

        int top = py + 34, bottom = py + ph - 10;
        g.enableScissor(px + 4, top, px + pw - 4, bottom);
        int y = top + 2 - Math.round(scroll);
        int colW = (pw - 36) / 2, cardH = 38;
        for (Achievements.Cat cat : Achievements.Cat.values()) {
            String head = switch (cat) {
                case PLAYTIME -> "PLAY TIME";
                case RIFT -> "THE RIFT";
                case MELON -> "MELONCLIENT";
            };
            g.text(this.font, head, px + 14, y + 2, accent, false);
            g.fill(px + 14 + this.font.width(head) + 6, y + 6, px + pw - 14, y + 7, 0x30FFFFFF);
            y += 16;
            int i = 0;
            for (Achievements.Ach a : Achievements.ALL) {
                if (a.cat() != cat) continue;
                int x = px + 14 + (i % 2) * (colW + 8);
                int cy = y + (i / 2) * (cardH + 6);
                drawCard(g, a, x, cy, colW, cardH, accent);
                i++;
            }
            y += ((i + 1) / 2) * (cardH + 6) + 8;
        }
        contentH = y + Math.round(scroll) - top;
        g.disableScissor();
        int viewH = bottom - top;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, contentH - viewH)));
    }

    private void drawCard(GuiGraphicsExtractor g, Achievements.Ach a, int x, int y, int w, int h, int accent) {
        boolean on = Achievements.unlocked(a);
        boolean hidden = a.secret() && !on;
        ClientSettingsScreen.fillRound(g, x, y, x + w, y + h, 6, on ? RkeColors.withAlpha(accent, 0x28) : 0x18FFFFFF);
        ClientSettingsScreen.outlineRound(g, x, y, x + w, y + h, 6, on ? accent : 0x50C8CDD2);
        Achievements.drawTrophy(g, x + 7, y + 11, accent, on);
        String name = hidden ? "???" : a.name();
        String desc = hidden ? "A secret achievement" : a.desc();
        g.text(this.font, name, x + 30, y + 6, on ? 0xFFFFFFFF : 0xFFB8C0C6, true);
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x + 30, y + 17);
        pose.scale(0.75f, 0.75f);
        g.text(this.font, desc, 0, 0, 0xFF8A949B, false);
        pose.popMatrix();
        if (on) {
            Long when = Achievements.data().unlocked.get(a.id());
            String date = when == null ? "" : DATE.format(Instant.ofEpochMilli(when));
            pose.pushMatrix();
            pose.translate(x + 30, y + 27);
            pose.scale(0.75f, 0.75f);
            g.text(this.font, "Unlocked " + date, 0, 0, accent, false);
            pose.popMatrix();
        } else if (!hidden && a.goal() > 1) {
            int bx0 = x + 30, bx1 = x + w - 8, by = y + 28;
            g.fill(bx0, by, bx1, by + 3, 0x30FFFFFF);
            g.fill(bx0, by, bx0 + Math.round((bx1 - bx0) * Achievements.progress(a)), by + 3, accent);
            String p = Achievements.progressText(a);
            pose.pushMatrix();
            pose.translate(bx1 - this.font.width(p) * 0.6f, y + 20);
            pose.scale(0.6f, 0.6f);
            g.text(this.font, p, 0, 0, 0xFFB8C0C6, false);
            pose.popMatrix();
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= (float) dy * 20;
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event, doubleClick);
    }
}
