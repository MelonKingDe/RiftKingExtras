package de.example.riftkingextras;

import de.example.riftkingextras.mixin.SlotAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

import java.util.List;

/**
 * The inventory screen (key E) in the RiftKingExtras style, taken over from RiftKingInv: armor on the left, the four
 * equipment items on the right, your character in the middle, inventory and hotbar below. Every slot has a frame and a
 * light background in the rarity color, two columns of purple buttons open the SkyBlock menus (left click and right
 * click open different ones), and a small player at the bottom controls the music.
 */
public class RiftInventoryScreen extends AbstractContainerScreen<InventoryMenu> {

    // ---- layout (GUI pixels) ----
    private static final int W = 180, H = 190;
    private static final int ARMOR_X = 36, ARMOR_Y = 19;             // item position, the slot box is 1 pixel larger
    private static final int EQUIP_X = W - 36 - 16, EQUIP_Y = 19;
    private static final int GRID_X = 10, GRID_Y = 95, HOTBAR_Y = 153;
    private static final int BANNER_W = 24, BTN = 14, BTN_STEP = 18;
    private static final int BANNER_Y = ARMOR_Y - 1;                 // same top as the armor and equipment slot boxes
    private static final int BANNER_H = 4 * 18;                      // and the same height (4 slot boxes)
    private static final int LEFT_BANNER_X = 6, RIGHT_BANNER_X = W - 6 - BANNER_W;
    private static final int PLAYER_Y = 176;                         // the music strip at the bottom

    private static final int ACCENT = 0xFFB060FF;
    private static final int PANEL = 0xF00E0E14;
    private static final int SLOT_BG = 0xB0181820;
    private static final int BTN_BG = 0xFF2A2533, BTN_BG_HOVER = 0xFF3A3150;      // dark gray-purple
    private static final int BTN_BORDER = 0xFF5B4B7A;

    private record Btn(int x, int y, String label, String left, String right) {}

    private final int[] origX, origY;
    private final Btn[] buttons;

    public RiftInventoryScreen(LocalPlayer player) {
        super(player.inventoryMenu, player.getInventory(), Component.literal("MelonClient"), W, H);

        // move the real slots to our layout (the original positions are restored when the screen closes)
        List<Slot> slots = this.menu.slots;
        origX = new int[slots.size()];
        origY = new int[slots.size()];
        for (int i = 0; i < slots.size(); i++) {
            Slot s = slots.get(i);
            origX[i] = s.x;
            origY[i] = s.y;
            int nx = -10000, ny = -10000; // crafting grid and offhand are hidden
            if (i >= 5 && i <= 8) {               // armor
                nx = ARMOR_X;
                ny = ARMOR_Y + (i - 5) * 18;
            } else if (i >= 9 && i <= 35) {       // inventory
                int n = i - 9;
                nx = GRID_X + (n % 9) * 18;
                ny = GRID_Y + (n / 9) * 18;
            } else if (i >= 36 && i <= 44) {      // hotbar
                nx = GRID_X + (i - 36) * 18;
                ny = HOTBAR_Y;
            }
            SlotAccessor acc = (SlotAccessor) s;
            acc.riftkingextras$setX(nx);
            acc.riftkingextras$setY(ny);
        }

        buttons = new Btn[]{
                // left column
                btn(LEFT_BANNER_X, 0, "COL", "collection", "recipes"),
                btn(LEFT_BANNER_X, 1, "QST", "quests", "chapters"),
                btn(LEFT_BANNER_X, 2, "SKL", "skills", "levels"),
                btn(LEFT_BANNER_X, 3, "GDE", "guides", null),
                // right column
                btn(RIGHT_BANNER_X, 0, "CFT", "craft", null),
                btn(RIGHT_BANNER_X, 1, "STO", "storage", "sacks"),
                btn(RIGHT_BANNER_X, 2, "PET", "pets", "loadouts"),
                btn(RIGHT_BANNER_X, 3, "WRP", "warps", "is"),
        };
    }

    private static Btn btn(int bannerX, int index, String label, String left, String right) {
        // 4 buttons of 14 pixels with 4 pixels between them: 2 pixels above the first and 2 below the last one
        return new Btn(bannerX + (BANNER_W - BTN) / 2, BANNER_Y + 2 + index * BTN_STEP, label, left, right);
    }

    @Override
    public void removed() {
        List<Slot> slots = this.menu.slots;
        for (int i = 0; i < slots.size() && i < origX.length; i++) {
            SlotAccessor acc = (SlotAccessor) slots.get(i);
            acc.riftkingextras$setX(origX[i]);
            acc.riftkingextras$setY(origY[i]);
        }
        super.removed();
    }

    private static final net.minecraft.resources.Identifier INV_LOGO =
            net.minecraft.resources.Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/inv_logo.png");
    private static final int LOGO_TW = 941, LOGO_TH = 177;

    /** The big MELON (melon) CLIENT logo above the panel; in co-op mode with " x Partner" after it. */
    private void drawLogo(GuiGraphicsExtractor g, int cx, int panelTop) {
        String partner = MiscConfig.coopMode ? MiscConfig.coopPartner.trim().toUpperCase(java.util.Locale.ROOT) : "";
        CoopLogo.Logo pl = MiscConfig.coopMode ? CoopLogo.get() : null;
        float ours = LOGO_TW / (float) LOGO_TH; // width per height of the MELON CLIENT logo
        if (pl != null) { // partner logo  x  MELON CLIENT: same letter height, on one line, together as wide as the inventory
            int xw = this.font.width("x"), gap = 7;
            float theirs = pl.cw() / (float) pl.ch();
            float[] own = CoopLogo.ownBand();
            float k = own[0] / Math.max(0.05f, pl.band()) * MiscConfig.coopSize / 100f; // partner height per own height, so the letters match (fine tuning: /mc coop size)
            float lhF = (W - 2 * gap - xw) / (k * theirs + ours);
            int lh = Math.max(6, Math.round(lhF)), ph = Math.max(6, Math.round(lhF * k));
            int pw = Math.round(ph * theirs), lw = W - 2 * gap - xw - pw;
            // the letters of both sit on one middle line
            float mid = Math.max(own[1] * lh, pl.bandMid() * ph);
            int baseY = Math.max(2, panelTop - 8 - Math.round(Math.max(lh - own[1] * lh, ph - pl.bandMid() * ph) + mid));
            int x = cx - W / 2;
            int py = baseY + Math.round(mid - pl.bandMid() * ph), ly = baseY + Math.round(mid - own[1] * lh);
            CoopLogo.drawing = true;
            try {
                g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, pl.id(), x, py, pl.u(), pl.v(), pw, ph, pl.cw(), pl.ch(), pl.width(), pl.height());
            } catch (RuntimeException ignored) {
            } finally {
                CoopLogo.drawing = false;
            }
            g.text(this.font, "x", x + pw + gap, baseY + Math.round(mid) - 4, Theme.accent(), true);
            try {
                g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, INV_LOGO, x + pw + 2 * gap + xw, ly, 0f, 0f, lw, lh, LOGO_TW, LOGO_TH, LOGO_TW, LOGO_TH);
            } catch (RuntimeException ignored) {
            }
            return;
        }
        if (!partner.isEmpty()) { // no partner logo found: MELON CLIENT  x  NAME as text, as wide as the inventory
            int xw = this.font.width("x"), gap = 7;
            int nameW = this.font.width(Component.literal(partner).withStyle(st -> st.withBold(true)));
            float ps = 1.4f;
            int lw = Math.max(40, W - 2 * gap - Math.round((xw + nameW) * ps));
            int lh = Math.round(lw / ours);
            int x = cx - W / 2, y = Math.max(2, panelTop - Math.max(lh, Math.round(8 * ps)) - 8);
            try {
                g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, INV_LOGO, x, y, 0f, 0f, lw, lh, LOGO_TW, LOGO_TH, LOGO_TW, LOGO_TH);
            } catch (RuntimeException ignored) {
            }
            var pose = g.pose();
            pose.pushMatrix();
            pose.translate(x + lw + gap, y + (lh - 8 * ps) / 2f + 1);
            pose.scale(ps, ps);
            g.text(this.font, "x", 0, 0, Theme.accent(), true);
            g.text(this.font, Component.literal(partner).withStyle(st -> st.withBold(true)), xw + Math.round(gap / ps), 0, 0xFFFFFFFF, true);
            pose.popMatrix();
            return;
        }
        int lw = W, lh = Math.round(W / ours); // alone: exactly as wide as the inventory
        int x = cx - W / 2, y = Math.max(2, panelTop - lh - 8);
        try {
            g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, INV_LOGO, x, y, 0f, 0f, lw, lh, LOGO_TW, LOGO_TH, LOGO_TW, LOGO_TH);
        } catch (RuntimeException ignored) {
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        int l = this.leftPos, t = this.topPos;

        // panel and header, like the HUDs; without the title bar the panel starts right above the buttons
        int top = t + panelTopOffset();
        TrackerHud.rrect(g, l, top, l + W, t + H, PANEL);
        TrackerHud.border(g, l, top, l + W, t + H, 0x55FFFFFF);
        GlowBorder.decorate(g, l, top, W, t + H - top, "invscreen");
        if (MiscConfig.invTitle) {
            TrackerHud.brand(g, this.font, l + 8, t + 4);
            String label = "INVENTORY";
            int labelRight = l + W - 8 - (InvButtonsConfig.enabled ? 12 : 0); // room for the edit button
            g.text(this.font, label, labelRight - this.font.width(label), t + 4, TrackerHud.MUTED, false);
            TrackerHud.rect(g, l + 6, t + TrackerHud.HEADER_H - 2, l + W - 6, t + TrackerHud.HEADER_H - 1, 0x22FFFFFF);
        }
        if (MiscConfig.invLogo) drawLogo(g, l + W / 2, top);

        // the two button columns
        drawBanner(g, l + LEFT_BANNER_X, t + BANNER_Y);
        drawBanner(g, l + RIGHT_BANNER_X, t + BANNER_Y);
        for (Btn b : buttons) {
            drawIconButton(g, l + b.x(), t + b.y(), b.label(), hit(mouseX, mouseY, l + b.x(), t + b.y(), BTN, BTN));
        }

        // your character
        TrackerHud.rrect(g, l + 56, t + 18, l + 124, t + 90, 0x66000000);
        TrackerHud.border(g, l + 56, t + 18, l + 124, t + 90, 0x22FFFFFF);
        if (this.minecraft != null && this.minecraft.player != null) {
            //#if MC >= 26.4
            net.minecraft.client.gui.screens.social.EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
                    g, l + 56, t + 18, l + 124, t + 90, 30f, 0.0625F, this.minecraft.player);
            //#else
            //$ InventoryScreen.extractEntityInInventoryFollowsMouse(
                    //$ g, l + 56, t + 18, l + 124, t + 90, 30, 0.0625F, mouseX, mouseY, this.minecraft.player);
            //#endif
        }

        // slot boxes: light rarity background and a 1 pixel frame (armor, inventory, hotbar)
        for (int i = 5; i <= 44; i++) {
            Slot s = this.menu.slots.get(i);
            box(g, l + s.x - 1, t + s.y - 1, s.getItem());
        }
        ItemStack[] equipment = InventoryHud.equipment();
        for (int k = 0; k < 4; k++) {
            box(g, l + EQUIP_X - 1, t + EQUIP_Y + k * 18 - 1, equipment[k]);
        }

        drawMusicStrip(g, l, t, mouseX, mouseY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        super.extractRenderState(g);
        int l = this.leftPos, t = this.topPos;
        InvButtons.render(g, this.font, l, t, W, H, mouseX, mouseY);
        drawEditToggle(g, l, t, mouseX, mouseY);

        // equipment items (they are no real slots)
        ItemStack[] equipment = InventoryHud.equipment();
        for (int k = 0; k < 4; k++) {
            ItemStack st = equipment[k];
            int x = l + EQUIP_X, y = t + EQUIP_Y + k * 18;
            if (!st.isEmpty()) {
                g.item(st, x, y);
                g.itemDecorations(this.font, st, x, y);
            }
            if (hit(mouseX, mouseY, x - 1, y - 1, 18, 18)) {
                TrackerHud.rrect(g, x, y, x + 16, y + 16, 0x40FFFFFF);
                if (!st.isEmpty()) {
                    g.setTooltipForNextFrame(this.font, st, mouseX, mouseY);
                } else {
                    g.setTooltipForNextFrame(this.font, Component.literal("Click: /stats"), mouseX, mouseY);
                }
            }
        }

        // button tooltips
        for (Btn b : buttons) {
            if (hit(mouseX, mouseY, l + b.x(), t + b.y(), BTN, BTN)) {
                String text = "Left click: /" + b.left() + (b.right() != null ? "   Right click: /" + b.right() : "");
                g.setTooltipForNextFrame(this.font, Component.literal(text), mouseX, mouseY);
            }
        }
        // music button tooltips
        String[] names = {"Previous song", "Play / pause", "Next song"};
        for (int i = 0; i < 3; i++) {
            if (musicActive() && hit(mouseX, mouseY, l + musicX(i), t + PLAYER_Y + 1, MUSIC_BTN_W, MUSIC_BTN_H)) {
                g.setTooltipForNextFrame(this.font, Component.literal(names[i]), mouseX, mouseY);
            }
        }

        { /* 26.4: slot tooltips come from the slot widgets */ }
    }

    /** No "Inventory" / "Crafting" labels. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY();
    }

    // ---- pieces ----

    /** A slot: dark box, a light background in the rarity color (like the inventory HUD) and a 1 pixel frame. */
    private static void box(GuiGraphicsExtractor g, int x, int y, ItemStack stack) {
        int rarity = ItemRarity.colorOf(stack);
        int frame = ItemRarity.frame(stack, rarity);
        TrackerHud.rrect(g, x, y, x + 18, y + 18, SLOT_BG);
        if (rarity != 0) TrackerHud.rrect(g, x, y, x + 18, y + 18, RkeColors.withAlpha(rarity, 0x30));
        TrackerHud.border(g, x, y, x + 18, y + 18, frame);
    }

    private static void drawBanner(GuiGraphicsExtractor g, int x, int y) {
        TrackerHud.rrect(g, x, y, x + BANNER_W, y + BANNER_H, RkeColors.withAlpha(ACCENT, 0x24));
        TrackerHud.border(g, x, y, x + BANNER_W, y + BANNER_H, RkeColors.withAlpha(ACCENT, 0x70));
    }

    /** A dark gray-purple button with a pixel icon that shows what it does. */
    private void drawIconButton(GuiGraphicsExtractor g, int x, int y, String icon, boolean hover) {
        TrackerHud.rrect(g, x, y, x + BTN, y + BTN, hover ? BTN_BG_HOVER : BTN_BG);
        TrackerHud.border(g, x, y, x + BTN, y + BTN, hover ? Theme.tint(ACCENT) : BTN_BORDER);
        ButtonIcons.draw(g, icon, x + (BTN - ButtonIcons.SIZE) / 2, y + (BTN - ButtonIcons.SIZE) / 2,
                hover ? 0xFFFFFFFF : Theme.tint(0xFFC9B4F0));
    }

    /** A custom dark gray-purple button with a short label. */
    private void drawButton(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean hover) {
        TrackerHud.rrect(g, x, y, x + w, y + h, hover ? BTN_BG_HOVER : BTN_BG);
        TrackerHud.border(g, x, y, x + w, y + h, hover ? Theme.tint(ACCENT) : BTN_BORDER);
        float scale = 0.7f;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x + (w - this.font.width(label) * scale) / 2f, y + (h - 8 * scale) / 2f);
        pose.scale(scale, scale);
        g.text(this.font, label, 0, 0, hover ? 0xFFFFFFFF : Theme.tint(0xFFD9C8FF), false);
        pose.popMatrix();
    }

    // ---- music strip at the bottom ----

    private static final int MUSIC_BTN_W = 18, MUSIC_BTN_H = 10;

    private static boolean musicActive() {
        return MusicConfig.enabled && MusicState.get().active();
    }

    /** x of the i-th music button (0 = previous, 1 = play/pause, 2 = next), relative to the panel. */
    private static int musicX(int i) {
        return W - 6 - 3 * MUSIC_BTN_W - 2 * 2 + i * (MUSIC_BTN_W + 2);
    }

    private void drawMusicStrip(GuiGraphicsExtractor g, int l, int t, int mouseX, int mouseY) {
        TrackerHud.rrect(g, l + 6, t + PLAYER_Y, l + W - 6, t + PLAYER_Y + 12, 0x40000000);
        if (!musicActive()) {
            g.text(this.font, "No music playing", l + 10, t + PLAYER_Y + 2, TrackerHud.MUTED, false);
            return;
        }
        MusicState.Snapshot s = MusicState.get();
        int textRight = l + musicX(0) - 6;
        String song = s.title() + " - " + s.artist();
        while (song.length() > 3 && l + 10 + this.font.width(song) > textRight) {
            song = song.substring(0, song.length() - 4) + "...";
        }
        g.text(this.font, song, l + 10, t + PLAYER_Y + 2, TrackerHud.LIGHT, false);

        String[] labels = {"|<", s.playing() ? "||" : ">", ">|"};
        for (int i = 0; i < 3; i++) {
            int bx = l + musicX(i), by = t + PLAYER_Y + 1;
            drawButton(g, bx, by, MUSIC_BTN_W, MUSIC_BTN_H, labels[i], hit(mouseX, mouseY, bx, by, MUSIC_BTN_W, MUSIC_BTN_H));
        }
    }

    private static boolean hit(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int button = event.button(); // 0 = left, 1 = right
        int l = this.leftPos, t = this.topPos;
        if (editToggleShown() && button == 0 && hit(mx, my, l + W - 15, t + 3, 11, 11)) {
            InvButtons.editMode = !InvButtons.editMode; // the small pencil in the corner
            return true;
        }
        if (InvButtons.click(mx, my, button, l, t, W, H)) return true;

        for (Btn b : buttons) {
            if (hit(mx, my, l + b.x(), t + b.y(), BTN, BTN)) {
                String command = button == 0 ? b.left() : (button == 1 ? b.right() : null);
                if (command != null) send(command);
                return true;
            }
        }
        for (int k = 0; k < 4; k++) {
            if (hit(mx, my, l + EQUIP_X - 1, t + EQUIP_Y + k * 18 - 1, 18, 18)) {
                send("stats");
                return true;
            }
        }
        if (musicActive() && button == 0) {
            String[] commands = {"previous", "playpause", "next"};
            for (int i = 0; i < 3; i++) {
                if (hit(mx, my, l + musicX(i), t + PLAYER_Y + 1, MUSIC_BTN_W, MUSIC_BTN_H)) {
                    MusicManager.send(commands[i]);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Without the title bar the panel is shorter at the top. */
    private static int panelTopOffset() {
        return MiscConfig.invTitle ? 0 : BANNER_Y - 5;
    }

    /**
     * The + for the edit mode sits in the title bar. Without the title bar it is hidden, except while you hold Shift
     * (or the edit mode is on), so the buttons can still be edited.
     */
    private boolean editToggleShown() {
        if (!InvButtonsConfig.enabled) return false;
        if (MiscConfig.invTitle || InvButtons.editMode) return true;
        try {
            long win = this.minecraft.getWindow().handle();
            return de.example.riftkingextras.compat.Input.shiftDown();
        } catch (Throwable e) {
            return false;
        }
    }

    /** The small button in the top right corner that switches the edit mode of the inventory buttons. */
    private void drawEditToggle(GuiGraphicsExtractor g, int l, int t, int mouseX, int mouseY) {
        if (!editToggleShown()) return;
        int x = l + W - 15, y = t + 3;
        boolean over = hit(mouseX, mouseY, x, y, 11, 11);
        boolean on = InvButtons.editMode;
        TrackerHud.rrect(g, x, y, x + 11, y + 11, on ? 0xFF6A4C93 : over ? BTN_BG_HOVER : BTN_BG);
        TrackerHud.border(g, x, y, x + 11, y + 11, on || over ? Theme.tint(ACCENT) : BTN_BORDER);
        int c = on || over ? 0xFFFFFFFF : Theme.tint(0xFFC9B4F0);
        TrackerHud.rect(g, x + 5, y + 3, x + 6, y + 8, c); // a plus
        TrackerHud.rect(g, x + 3, y + 5, x + 8, y + 6, c);
        if (over) {
            g.setTooltipForNextFrame(this.font, Component.literal(on ? "Done editing the inventory buttons"
                    : "Edit the inventory buttons"), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (InvButtons.drag(event.x(), event.y())) return true;
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (InvButtons.release(this.minecraft)) return true;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (InvButtons.scroll(scrollY)) return true;
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (InvButtons.key(event.key())) return true;
        return super.keyPressed(event);
    }

    private static void send(String command) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null) p.connection.sendCommand(command);
    }
}
