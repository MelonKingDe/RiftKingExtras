package de.example.riftkingextras;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * The disconnect screen in the RKE style: why you were disconnected, the auto reconnect countdown (if it is on) and
 * the buttons Rejoin, cancel the reconnect, server list and main menu.
 */
public class RkeDisconnectScreen extends Screen {
    private record Btn(String label, int x, int y, int w, int h, Runnable action, boolean primary) {}

    private final Component titleText;
    private final Component reason;
    private final String server;
    private final List<Btn> buttons = new ArrayList<>();

    public RkeDisconnectScreen(DisconnectedScreen original) {
        super(Component.literal("Disconnected"));
        this.titleText = original.getTitle();
        this.reason = reasonOf(original);
        this.server = AutoRejoin.lastServerName();
    }

    /** The reason from the vanilla screen (field "details" with reason(), or the first text field). */
    static Component reasonOf(DisconnectedScreen screen) {
        try {
            for (Field f : DisconnectedScreen.class.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                f.setAccessible(true);
                Object v = f.get(screen);
                if (v == null) continue;
                if (v.getClass().getSimpleName().contains("DisconnectionDetails")) {
                    Method m = v.getClass().getMethod("reason");
                    Object r = m.invoke(v);
                    if (r instanceof Component c) return c;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
        return Component.literal("Connection lost");
    }

    public String reasonText() {
        return reason.getString();
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        float t = (System.currentTimeMillis() % 3_600_000L) / 1000f;
        int bands = 40;
        for (int i = 0; i < bands; i++) {
            float k = Math.abs(i - bands / 2f) / (bands / 2f);
            int r = (int) (0x1C - 0x12 * k), gg = (int) (0x0A - 0x06 * k), b = (int) (0x30 - 0x1E * k);
            TrackerHud.rect(g, 0, i * this.height / bands, this.width, (i + 1) * this.height / bands, 0xFF000000 | r << 16 | gg << 8 | b);
        }
        // a broken rift line behind everything: the connection that tore
        int cx = this.width / 2;
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 2f);
        for (int y = 0; y < this.height; y += 2) {
            double u = y / (double) this.height;
            int x = cx + (int) ((Math.sin(u * 19 + 1.3) * 0.5 + Math.sin(u * 47) * 0.25) * this.width * 0.05);
            boolean gap = u > 0.44 && u < 0.56; // torn in the middle
            if (gap) continue;
            TrackerHud.rect(g, x - 3, y, x + 4, y + 2, (int) (0x18 + 0x10 * pulse) << 24 | 0xB060FF);
            TrackerHud.rect(g, x, y, x + 1, y + 2, (int) (0x60 + 0x40 * pulse) << 24 | 0xE8C8FF);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        super.extractRenderState(g);
        Font font = this.font;
        buttons.clear();

        int pw = Math.min(this.width - 40, 330);
        List<FormattedCharSequence> lines = font.split(reason, pw - 24);
        if (lines.size() > 8) lines = lines.subList(0, 8);
        boolean pending = AutoRejoin.reconnectPending();
        int ph = 52 + lines.size() * 10 + (pending ? 26 : 6) + 58;
        int px = (this.width - pw) / 2, py = (this.height - ph) / 2;

        TrackerHud.rrect(g, px, py, px + pw, py + ph, 0xF00E0A16);
        TrackerHud.border(g, px, py, px + pw, py + ph, Theme.tint(0x99B060FF));
        GlowBorder.decorate(g, px, py, pw, ph, "menus");

        Logo.crystal(g, px + 12, py + 10, 16);
        g.text(font, Component.literal("DISCONNECTED"), px + 32, py + 11, 0xFFFF6070, true);
        String sub = server != null && !server.isEmpty() ? server : titleText.getString();
        g.text(font, sub, px + 32, py + 22, 0xFF9AA0AA, false);
        TrackerHud.rect(g, px + 10, py + 36, px + pw - 10, py + 37, 0x33FFFFFF);

        int y = py + 44;
        for (FormattedCharSequence line : lines) {
            g.text(font, line, px + (pw - font.width(line)) / 2, y, 0xFFFFFFFF, false);
            y += 10;
        }
        y += 6;

        if (pending) {
            int left = AutoRejoin.secondsLeft(), total = Math.max(1, RkeConfig.rejoinReconnectDelay);
            String txt = "Reconnecting in " + left + "s";
            g.text(font, txt, px + (pw - font.width(txt)) / 2, y, Theme.tint(0xFFC890FF), false);
            int bw = pw - 60, bx = px + 30, byy = y + 12;
            TrackerHud.rrect(g, bx, byy, bx + bw, byy + 4, 0x33FFFFFF);
            float frac = 1f - Math.min(1f, AutoRejoin.millisLeft() / (total * 1000f));
            TrackerHud.rrect(g, bx, byy, bx + Math.max(3, Math.round(bw * frac)), byy + 4, Theme.tint(0xFFB060FF));
            y += 26;
        }

        // buttons: two rows
        int gap = 6, bw2 = (pw - 20 - gap) / 2, bh = 20;
        add(new Btn("Rejoin", px + 10, y, bw2, bh, this::rejoin, true));
        if (pending) add(new Btn("Cancel reconnect", px + 10 + bw2 + gap, y, bw2, bh, AutoRejoin::cancelReconnect, false));
        else add(new Btn("Server list", px + 10 + bw2 + gap, y, bw2, bh, this::serverList, false));
        y += bh + gap;
        if (pending) {
            add(new Btn("Server list", px + 10, y, bw2, bh, this::serverList, false));
            add(new Btn("Main menu", px + 10 + bw2 + gap, y, bw2, bh, this::mainMenu, false));
        } else {
            add(new Btn("Main menu", px + 10, y, pw - 20, bh, this::mainMenu, false));
        }
        for (Btn b : buttons) {
            boolean hover = mouseX >= b.x() && mouseX < b.x() + b.w() && mouseY >= b.y() && mouseY < b.y() + b.h();
            int bg = b.primary() ? (hover ? 0xFF8A40E0 : 0xFF6A2AB0) : (hover ? Theme.tint(0x40B060FF) : 0x20FFFFFF);
            TrackerHud.rrect(g, b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), bg);
            TrackerHud.border(g, b.x(), b.y(), b.x() + b.w(), b.y() + b.h(), hover ? Theme.tint(0xFFB060FF) : Theme.tint(0x55B060FF));
            g.text(font, b.label(), b.x() + (b.w() - font.width(b.label())) / 2, b.y() + 6, 0xFFFFFFFF, false);
        }
    }

    private void add(Btn b) {
        buttons.add(b);
    }

    // ------------------------------------------------------------------ actions

    private void rejoin() {
        AutoRejoin.reconnectNow(this.minecraft);
    }

    private void serverList() {
        AutoRejoin.cancelReconnect();
        try {
            Class<?> c = Class.forName("net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen");
            this.minecraft.gui.setScreen((Screen) c.getConstructor(Screen.class).newInstance(new TitleScreen()));
        } catch (ReflectiveOperationException | RuntimeException e) {
            mainMenu();
        }
    }

    private void mainMenu() {
        AutoRejoin.cancelReconnect();
        this.minecraft.gui.setScreen(new TitleScreen());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Btn b : new ArrayList<>(buttons)) {
            if (event.x() >= b.x() && event.x() < b.x() + b.w() && event.y() >= b.y() && event.y() < b.y() + b.h()) {
                b.action().run();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 257 || event.key() == 335) { // Enter: rejoin
            rejoin();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
