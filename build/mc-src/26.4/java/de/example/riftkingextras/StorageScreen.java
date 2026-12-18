package de.example.riftkingextras;

import de.example.riftkingextras.mixin.SlotAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The storage overlay: all ender chest pages and backpacks in one scrollable screen, always in view. The page you open
 * is highlighted and its slots are the real ones (you use it like the normal storage); the other pages show what they
 * contained when you last opened them. Under it: the page shortcuts, a search over everything, and your inventory.
 * Scrolling: mouse wheel, the scrollbar, or the scrollbar track.
 */
public class StorageScreen extends AbstractContainerScreen<AbstractContainerMenu> {
    private static final int ACCENT = 0xFFB060FF;
    private static final int PANEL = 0xF00E0E14;
    private static final int SLOT_BG = 0xB0181820;
    private static final int CELL = 18, PAD = 4, HEADER = 14, TILE_GAP = 8, BAR_W = 8, MARGIN = 10;
    private static final int TILE_W = 9 * CELL + 2 * PAD;
    private static final int INV_W = 9 * CELL + 16, INV_H = 118;
    private static final int SHORT_W = 170, SHORT_H = 76;

    private static float scroll = 0;   // kept when you go to another page
    private static String lastQuery = "";

    private final ChestMenu chest;                 // the open storage menu, or null (opened with the command)
    private final StorageTitles.Page selected;     // the open page, or null (overview menu / command)
    private final int[] origX, origY;
    private final List<Slot> pageSlots = new ArrayList<>();
    private final List<Slot> playerSlots = new ArrayList<>();
    private final String[] keys = new String[StorageTitles.ENDER_CHEST_PAGES + StorageTitles.BACKPACK_PAGES];

    private EditBox searchBox;
    private boolean dragging = false;
    private boolean revealed = false;
    private String previousQuery = "";
    private ItemStack hoverStack = null;
    private ScreenRectangle itemScissor = null;

    public StorageScreen(AbstractContainerMenu menu, Inventory inventory, Component title) {
        // a huge size: nothing on the screen counts as "outside", so a click on an empty spot never drops the carried item
        super(menu, inventory, title, Short.MAX_VALUE, Short.MAX_VALUE);
        this.chest = menu instanceof ChestMenu c ? c : null;
        this.selected = StorageTitles.parse(ScoreboardModel.plain(title));
        for (int i = 0; i < StorageTitles.ENDER_CHEST_PAGES; i++) keys[i] = "EC" + (i + 1);
        for (int i = 0; i < StorageTitles.BACKPACK_PAGES; i++) keys[StorageTitles.ENDER_CHEST_PAGES + i] = "BP" + (i + 1);

        List<Slot> slots = menu.slots;
        origX = new int[slots.size()];
        origY = new int[slots.size()];
        int chestSlots = chest == null ? 0 : chest.getRowCount() * 9;
        for (int i = 0; i < slots.size(); i++) {
            Slot s = slots.get(i);
            origX[i] = s.x;
            origY[i] = s.y;
            if (s.container instanceof Inventory && s.getContainerSlot() < 36) playerSlots.add(s);
            else if (selected != null && i < chestSlots) pageSlots.add(s);
        }
    }

    // ------------------------------------------------------------------ layout

    private record Layout(int ux0, int uy0, int ux1, int uy1, int vx0, int vy0, int vx1, int vy1,
                          int cols, int gridX, int invX, int invY, boolean showShortcut, int shortX, int shortY) {}

    private Layout layout() {
        int availW = this.width - 2 * MARGIN;
        int cols = Math.max(1, Math.min(9, (availW - (8 + 4 + BAR_W + 8) + TILE_GAP) / (TILE_W + TILE_GAP))); // as many as fit
        int gridW = cols * TILE_W + (cols - 1) * TILE_GAP;
        int panelW = 8 + gridW + 4 + BAR_W + 8; // the panel ends where the pages and the scrollbar end
        int ux0 = (this.width - panelW) / 2, ux1 = ux0 + panelW, uy0 = MARGIN;
        int uy1 = Math.max(uy0 + 100, this.height - MARGIN - INV_H - 8);
        int vx0 = ux0 + 8, vx1 = vx0 + gridW, vy0 = uy0 + 8, vy1 = uy1 - 8;

        int invX = (this.width - INV_W) / 2; // the inventory is centered at the bottom
        int by = uy1 + 8;
        int shortX = invX - 12 - SHORT_W;     // the shortcuts sit to the left of it, if there is room
        return new Layout(ux0, uy0, ux1, uy1, vx0, vy0, vx1, vy1, cols, vx0, invX, by, shortX >= MARGIN, shortX, by);
    }

    /** The rows of storage slots of a page: the first row of the menu holds buttons and is not shown. */
    private int rowsOf(String key) {
        int total;
        if (selected != null && chest != null && key.equals(selected.key())) {
            total = chest.getRowCount();
        } else {
            StoragePage page = StorageCache.peek(key);
            total = page != null ? page.rows : key.startsWith("EC") ? 6 : 4;
        }
        return Math.max(1, total - 1);
    }

    private int tileHeight(String key) {
        return HEADER + rowsOf(key) * CELL + PAD * 2;
    }

    /** Height of every row of tiles. */
    private int[] rowHeights(int cols) {
        int rowCount = (keys.length + cols - 1) / cols;
        int[] heights = new int[rowCount];
        for (int i = 0; i < keys.length; i++) heights[i / cols] = Math.max(heights[i / cols], tileHeight(keys[i]));
        return heights;
    }

    private int contentHeight(int[] rowHeights) {
        int sum = 0;
        for (int h : rowHeights) sum += h + TILE_GAP;
        return sum;
    }

    /** y of the top of a row of tiles, relative to the content (before scrolling). */
    private static int rowTop(int[] rowHeights, int row) {
        int y = 0;
        for (int r = 0; r < row; r++) y += rowHeights[r] + TILE_GAP;
        return y;
    }

    private float maxScroll(Layout l, int[] rowHeights) {
        return Math.max(0, contentHeight(rowHeights) - (l.vy1() - l.vy0()));
    }

    // ------------------------------------------------------------------ setup

    @Override
    protected void init() {
        super.init();
        this.leftPos = 0; // the whole screen belongs to this overlay, slot positions are absolute
        this.topPos = 0;

        Layout l = layout();
        searchBox = new EditBox(this.font, l.invX() + 6, l.invY() + 6, INV_W - 12, 16, Component.literal("Search"));
        searchBox.setMaxLength(40);
        searchBox.setHint(Component.literal("Search all pages..."));
        searchBox.setValue(lastQuery);
        this.addRenderableWidget(searchBox);
    }

    @Override
    public void removed() {
        List<Slot> slots = this.menu.slots;
        for (int i = 0; i < slots.size() && i < origX.length; i++) {
            SlotAccessor acc = (SlotAccessor) slots.get(i);
            acc.riftkingextras$setX(origX[i]);
            acc.riftkingextras$setY(origY[i]);
        }
        lastQuery = searchBox == null ? lastQuery : searchBox.getValue();
        StorageItemCache.clear();
        super.removed();
    }

    private static void place(Slot s, int x, int y) {
        SlotAccessor acc = (SlotAccessor) s;
        acc.riftkingextras$setX(x);
        acc.riftkingextras$setY(y);
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        Layout l = layout();
        int[] rowHeights = rowHeights(l.cols());
        String query = searchBox == null ? "" : searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        lastQuery = searchBox == null ? lastQuery : searchBox.getValue();

        // scroll to the open page once, and to the first match when the search text changes
        if (!revealed) {
            revealed = true;
            int index = selectedIndex();
            if (index >= 0) {
                int top = rowTop(rowHeights, index / l.cols());
                int bottom = top + rowHeights[index / l.cols()];
                int viewH = l.vy1() - l.vy0();
                if (top < scroll || bottom > scroll + viewH) scroll = top;
            }
        }
        if (!query.equals(previousQuery)) {
            previousQuery = query;
            if (!query.isEmpty()) {
                for (int i = 0; i < keys.length; i++) {
                    StoragePage p = StorageCache.peek(keys[i]);
                    if (p != null && matchCounts.getOrDefault(p, p.matches(query)) > 0) {
                        scroll = rowTop(rowHeights, i / l.cols());
                        break;
                    }
                }
            }
        }
        scroll = Math.max(0, Math.min(scroll, maxScroll(l, rowHeights)));

        // upper panel
        TrackerHud.rrect(g, l.ux0(), l.uy0(), l.ux1(), l.uy1(), PANEL);
        TrackerHud.border(g, l.ux0(), l.uy0(), l.ux1(), l.uy1(), 0x55FFFFFF);
        GlowBorder.decorate(g, l.ux0(), l.uy0(), l.ux1() - l.ux0(), l.uy1() - l.uy0(), "storage");

        // hide every real slot, then place the ones that are visible
        for (Slot s : this.menu.slots) place(s, -10000, -10000);
        hoverStack = null;
        int viewTop = l.vy0(), viewBottom = l.vy1();
        StorageCache.buildParsed(Minecraft.getInstance(), 4_000_000L); // finish loading saved pages, at most 4 ms per frame
        updateMatchCounts(query);

        g.enableScissor(l.vx0() - 2, viewTop, l.vx1() + 2, viewBottom);
        itemScissor = new ScreenRectangle(l.vx0() - 2, viewTop, l.vx1() - l.vx0() + 4, viewBottom - viewTop);
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i];
            int row = i / l.cols(), col = i % l.cols();
            int tx = l.gridX() + col * (TILE_W + TILE_GAP);
            int ty = viewTop - Math.round(scroll) + rowTop(rowHeights, row);
            int th = tileHeight(key);
            if (ty + th < viewTop || ty > viewBottom) continue; // not visible

            boolean isSelected = selected != null && key.equals(selected.key());
            StoragePage page = StorageCache.peek(key);
            boolean hover = mouseX >= tx && mouseX < tx + TILE_W && mouseY >= Math.max(ty, viewTop)
                    && mouseY < Math.min(ty + th, viewBottom);

            TrackerHud.rrect(g, tx, ty, tx + TILE_W, ty + th, 0xA0181820);
            if (isSelected) { // the open page is highlighted
                TrackerHud.border(g, tx - 1, ty - 1, tx + TILE_W + 1, ty + th + 1, Theme.tint(ACCENT));
                TrackerHud.border(g, tx, ty, tx + TILE_W, ty + th, Theme.tint(ACCENT));
            } else {
                TrackerHud.border(g, tx, ty, tx + TILE_W, ty + th, hover ? RkeColors.withAlpha(ACCENT, 0xAA) : 0x33FFFFFF);
            }
            g.text(this.font, StorageTitles.labelFor(key), tx + PAD + 2, ty + 3, isSelected ? Theme.tint(ACCENT) : 0xFFFFFFFF, false);

            // status on the right of the header
            String status = "";
            int statusColor = TrackerHud.MUTED;
            if (!query.isEmpty() && page != null) {
                int found = matchCounts.getOrDefault(page, 0);
                status = found == 0 ? "-" : found + " found";
                statusColor = found == 0 ? TrackerHud.MUTED : Theme.tint(ACCENT);
            } else if (page != null && !isSelected) {
                long minutes = Math.max(0, (System.currentTimeMillis() - page.time) / 60000);
                status = minutes < 60 ? minutes + "m ago" : minutes < 2880 ? (minutes / 60) + "h ago" : (minutes / 1440) + "d ago";
            }
            if (!status.isEmpty()) g.text(this.font, status, tx + TILE_W - PAD - 2 - this.font.width(status), ty + 3, statusColor, false);

            int rows = rowsOf(key);
            if (page == null && !isSelected) {
                String text = StorageCache.loading() ? "Loading..." : "Not opened yet - click to open";
                g.text(this.font, text, tx + (TILE_W - this.font.width(text)) / 2, ty + HEADER + rows * CELL / 2 - 4, TrackerHud.MUTED, false);
                continue;
            }

            for (int idx = 0; idx < rows * 9; idx++) {
                int sx = tx + PAD + (idx % 9) * CELL, sy = ty + HEADER + (idx / 9) * CELL;
                if (sy + CELL <= viewTop || sy >= viewBottom) continue; // outside the view: nothing to draw
                boolean fullyVisible = sy >= viewTop && sy + CELL <= viewBottom;
                TrackerHud.rect(g, sx + 1, sy + 1, sx + CELL - 1, sy + CELL - 1, SLOT_BG);

                int src = idx + 9; // the first row of the menu (the buttons) is skipped
                ItemStack stack = isSelected && src < pageSlots.size() ? pageSlots.get(src).getItem()
                        : page != null && src < page.stacks.length ? page.stacks[src] : ItemStack.EMPTY;
                boolean match = !query.isEmpty() && page != null && src < page.search.length && page.search[src].contains(query);

                if (isSelected && src < pageSlots.size() && fullyVisible) {
                    place(pageSlots.get(src), sx + 1, sy + 1); // the real slot sits here
                } else if (!stack.isEmpty()) {
                    if (isSelected) { // the open page shows the live items
                        g.item(stack, sx + 1, sy + 1);
                        g.itemDecorations(this.font, stack, sx + 1, sy + 1);
                    } else {
                        StorageItemCache.draw(g, stack, sx + 1, sy + 1, itemScissor);
                    }
                    if (!query.isEmpty() && !match) TrackerHud.rect(g, sx, sy, sx + CELL, sy + CELL, 0xB00E0E14); // dim
                    if (mouseX >= sx && mouseX < sx + CELL && mouseY >= Math.max(sy, viewTop) && mouseY < Math.min(sy + CELL, viewBottom)) {
                        hoverStack = stack;
                    }
                }
                if (match) TrackerHud.border(g, sx, sy, sx + CELL, sy + CELL, Theme.tint(ACCENT));
            }
        }
        g.disableScissor();

        // scrollbar
        int trackX = l.vx1() + 4, trackH = l.vy1() - l.vy0();
        TrackerHud.rrect(g, trackX, l.vy0(), trackX + BAR_W, l.vy1(), 0x33FFFFFF);
        float max = maxScroll(l, rowHeights);
        if (max > 0) {
            int thumbH = Math.max(16, Math.round(trackH * (trackH / (float) contentHeight(rowHeights))));
            int thumbY = l.vy0() + Math.round((trackH - thumbH) * (scroll / max));
            TrackerHud.rrect(g, trackX, thumbY, trackX + BAR_W, thumbY + thumbH, dragging ? Theme.tint(ACCENT) : Theme.tint(0xAAC9B4F0));
        }

        drawBottom(g, l, mouseX, mouseY);
    }

    // how many slots of each page match the search; computed again only when the text or a page changes
    private final java.util.IdentityHashMap<StoragePage, Integer> matchCounts = new java.util.IdentityHashMap<>();
    private String countedQuery = null;

    private void updateMatchCounts(String query) {
        if (!query.equals(countedQuery)) {
            countedQuery = query;
            matchCounts.clear();
        }
        if (query.isEmpty()) return;
        for (String key : keys) {
            StoragePage p = StorageCache.peek(key);
            if (p != null && !matchCounts.containsKey(p)) matchCounts.put(p, p.matches(query));
        }
        if (matchCounts.size() > 64) matchCounts.clear(); // old copies of pages that changed
    }

    private int selectedIndex() {
        if (selected == null) return -1;
        for (int i = 0; i < keys.length; i++) if (keys[i].equals(selected.key())) return i;
        return -1;
    }

    /** The shortcut buttons, the search panel and your inventory. */
    private void drawBottom(GuiGraphicsExtractor g, Layout l, int mouseX, int mouseY) {
        // your inventory (the real slots) with the search box above it
        TrackerHud.rrect(g, l.invX(), l.invY(), l.invX() + INV_W, l.invY() + INV_H, PANEL);
        TrackerHud.border(g, l.invX(), l.invY(), l.invX() + INV_W, l.invY() + INV_H, 0x55FFFFFF);
        GlowBorder.decorate(g, l.invX(), l.invY(), INV_W, INV_H, "storage");
        for (Slot s : playerSlots) {
            int cs = s.getContainerSlot();
            int x, y;
            if (cs >= 9) {
                int n = cs - 9;
                x = l.invX() + 8 + (n % 9) * CELL + 1;
                y = l.invY() + 30 + (n / 9) * CELL + 1;
            } else {
                x = l.invX() + 8 + cs * CELL + 1;
                y = l.invY() + 30 + 3 * CELL + 4 + 1;
            }
            place(s, x, y);
            ItemStack stack = s.getItem();
            int rarity = ItemRarity.colorOf(stack);
            int frame = ItemRarity.frame(stack, rarity);
            TrackerHud.rrect(g, x - 1, y - 1, x + 17, y + 17, SLOT_BG);
            if (rarity != 0) TrackerHud.rrect(g, x - 1, y - 1, x + 17, y + 17, RkeColors.withAlpha(rarity, 0x30));
            TrackerHud.border(g, x - 1, y - 1, x + 17, y + 17, frame);
        }

        // shortcuts to every page
        if (!l.showShortcut()) return;
        int sx = l.shortX(), sy = l.shortY();
        TrackerHud.rrect(g, sx, sy, sx + SHORT_W, sy + SHORT_H, PANEL);
        TrackerHud.border(g, sx, sy, sx + SHORT_W, sy + SHORT_H, 0x55FFFFFF);
        GlowBorder.decorate(g, sx, sy, SHORT_W, SHORT_H, "storage");
        g.text(this.font, "SHORTCUT", sx + 8, sy + 4, TrackerHud.MUTED, false);
        for (int i = 0; i < keys.length; i++) {
            int[] pos = shortcutPos(l, i);
            String key = keys[i];
            boolean current = selected != null && key.equals(selected.key());
            boolean hover = mouseX >= pos[0] && mouseX < pos[0] + 16 && mouseY >= pos[1] && mouseY < pos[1] + 16;
            boolean known = StorageCache.peek(key) != null;
            boolean enderChest = key.startsWith("EC");
            int base = enderChest ? 0xFF2A2533 : 0xFF33291F;
            TrackerHud.rrect(g, pos[0], pos[1], pos[0] + 16, pos[1] + 16, current ? 0xFF6A4C93 : hover ? 0xFF3A3150 : base);
            TrackerHud.border(g, pos[0], pos[1], pos[0] + 16, pos[1] + 16,
                    current || hover ? Theme.tint(ACCENT) : enderChest ? 0xFF5B4B7A : 0xFF7A6240);
            String label = key.substring(2);
            int color = current || hover ? 0xFFFFFFFF : known ? (enderChest ? Theme.tint(0xFFD9C8FF) : 0xFFF0D9A0) : 0xFF6B7078;
            g.text(this.font, label, pos[0] + (16 - this.font.width(label)) / 2, pos[1] + 4, color, false);
        }
    }

    /** x, y of the i-th shortcut button: ender chest row, then backpacks 1-9 and 10-18. */
    private static int[] shortcutPos(Layout l, int i) {
        int row, col;
        if (i < StorageTitles.ENDER_CHEST_PAGES) {
            row = 0;
            col = i;
        } else {
            int b = i - StorageTitles.ENDER_CHEST_PAGES;
            row = 1 + b / 9;
            col = b % 9;
        }
        return new int[]{l.shortX() + 8 + col * 18, l.shortY() + 16 + row * 18};
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY(); float delta = g.partialTicks();
        super.extractRenderState(g);
        if (hoverStack != null && !hoverStack.isEmpty()) g.setTooltipForNextFrame(this.font, hoverStack, mouseX, mouseY);
        { /* 26.4: slot tooltips come from the slot widgets */ }
    }

    /** No "Inventory" / title labels of the vanilla layout. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor g) { int mouseX = g.mouseX(); int mouseY = g.mouseY();
    }

    // ------------------------------------------------------------------ input

    private void openPage(String key) {
        if (selected == null && chest != null && clickOverviewButton(key)) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) player.connection.sendCommand(StorageTitles.commandFor(key.substring(0, 2), Integer.parseInt(key.substring(2))));
    }

    /** In the Storage overview the pages are items ("Ender Chest Page 3", "Backpack Slot 5"): clicking one opens it. */
    private boolean clickOverviewButton(String key) {
        boolean ec = key.startsWith("EC");
        String number = key.substring(2);
        java.util.regex.Pattern p = java.util.regex.Pattern.compile(ec ? "(?i)ender chest page " + number + "\\b" : "(?i)backpack slot " + number + "\\b");
        int chestSlots = chest.getRowCount() * 9;
        for (int i = 0; i < chestSlots && i < this.menu.slots.size(); i++) {
            Slot s = this.menu.slots.get(i);
            if (s.hasItem() && p.matcher(ScoreboardModel.plain(s.getItem().getHoverName())).find()) {
                //#if MC >= 26.4
                DirectSlotClicks.send(this, s, s.index, 0, net.minecraft.world.inventory.ContainerInput.PICKUP);
                //#else
                //$ this.slotClicked(s, s.index, 0, net.minecraft.world.inventory.ContainerInput.PICKUP);
                //#endif
                debug("overview: clicked slot " + s.index + " for " + key);
                return true;
            }
        }
        debug("overview: no button found for " + key + ", sending the command");
        return false;
    }

    private void setScrollFromMouse(Layout l, double mouseY) {
        int[] rowHeights = rowHeights(l.cols());
        float max = maxScroll(l, rowHeights);
        int trackH = l.vy1() - l.vy0();
        int thumbH = Math.max(16, Math.round(trackH * (trackH / (float) contentHeight(rowHeights))));
        double ratio = (mouseY - l.vy0() - thumbH / 2.0) / Math.max(1, trackH - thumbH);
        scroll = (float) Math.max(0, Math.min(max, ratio * max));
    }

    /** The key of the tile at this position (inside the viewport), or null. */
    private String tileAt(Layout l, double mx, double my) {
        int[] rowHeights = rowHeights(l.cols());
        for (int i = 0; i < keys.length; i++) {
            int row = i / l.cols(), col = i % l.cols();
            int tx = l.gridX() + col * (TILE_W + TILE_GAP);
            int ty = l.vy0() - Math.round(scroll) + rowTop(rowHeights, row);
            if (mx >= tx && mx < tx + TILE_W && my >= ty && my < ty + tileHeight(keys[i])) return keys[i];
        }
        return null;
    }

    // the last clicks, for /mc storagedebug
    private static final java.util.ArrayDeque<String> DEBUG = new java.util.ArrayDeque<>();

    private static void debug(String line) {
        synchronized (DEBUG) {
            DEBUG.addLast(line);
            while (DEBUG.size() > 25) DEBUG.removeFirst();
        }
    }

    /** The last clicks in the storage screen with what was under the mouse. */
    public static String debugDump() {
        synchronized (DEBUG) {
            return DEBUG.isEmpty() ? "(no clicks in the storage screen yet)" : String.join("\n", DEBUG);
        }
    }

    /** The real slot under the mouse (slot positions are absolute here), or null. */
    private Slot slotAt(double mx, double my) {
        for (Slot s : this.menu.slots) {
            if (s.isActive() && mx >= s.x - 1 && mx < s.x + 17 && my >= s.y - 1 && my < s.y + 17) return s;
        }
        return null;
    }

    /** Straight to the server, so no other mod can turn the click into a middle click (see DirectSlotClicks). */
    //#if MC >= 26.4
    @Override
    protected void slotClicked(net.minecraft.client.gui.components.inventory.SlotWidget widget, int slotId, int button,
                               net.minecraft.world.inventory.ContainerInput input) {
        DirectSlotClicks.send(this, widget == null ? null : widget.slot(), slotId, button, input);
    }
    //#else
    //$ @Override
    //$ protected void slotClicked(Slot slot, int slotId, int button, net.minecraft.world.inventory.ContainerInput input) {
        //$ this.onMouseClickAction(slot, input);
        //$ DirectSlotClicks.send(this, slot, slotId, button, input);
    //$ }
    //#endif

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean handled = clicked(event, doubleClick);
        try {
            Slot s = slotAt(event.x(), event.y());
            var player = Minecraft.getInstance().player;
            debug(String.format(Locale.ROOT, "click %.0f,%.0f b%d | title='%s' page=%s chest=%s menuId=%d playerMenuId=%d pageSlots=%d slot=%s item='%s' carried='%s' handled=%s focus=%s",
                    event.x(), event.y(), event.button(), ScoreboardModel.plain(this.title), selected == null ? "-" : selected.key(),
                    chest != null, this.menu.containerId, player == null ? -1 : player.containerMenu.containerId, pageSlots.size(),
                    s == null ? "none" : s.index + "@" + s.x + "," + s.y, s == null ? "" : s.getItem().getHoverName().getString(),
                    this.menu.getCarried().getHoverName().getString(), handled,
                    this.getFocused() == null ? "-" : this.getFocused().getClass().getSimpleName()));
        } catch (Throwable ignored) {
        }
        return handled;
    }

    private boolean clicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        Layout l = layout();
        if (event.button() == 0) {
            if (mx >= l.vx1() + 2 && mx <= l.vx1() + 6 + BAR_W && my >= l.vy0() && my <= l.vy1()) {
                dragging = true;
                setScrollFromMouse(l, my);
                return true;
            }
            if (l.showShortcut()) {
                for (int i = 0; i < keys.length; i++) {
                    int[] pos = shortcutPos(l, i);
                    if (mx >= pos[0] && mx < pos[0] + 16 && my >= pos[1] && my < pos[1] + 16) {
                        if (selected == null || !keys[i].equals(selected.key())) openPage(keys[i]);
                        return true;
                    }
                }
            }
            if (mx >= l.vx0() && mx < l.vx1() && my >= l.vy0() && my < l.vy1()) {
                String key = tileAt(l, mx, my);
                if (key != null && (selected == null || !key.equals(selected.key()))) { // another page: open it
                    openPage(key);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragging) {
            setScrollFromMouse(layout(), event.y());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        Layout l = layout();
        if (mouseX >= l.ux0() && mouseX < l.ux1() && mouseY >= l.uy0() && mouseY < l.uy1()) {
            scroll = (float) Math.max(0, Math.min(maxScroll(l, rowHeights(l.cols())), scroll - scrollY * 24));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // while you type in the search box, keys like "e" must not close the screen
        if (searchBox != null && searchBox.isFocused() && event.key() != 256) {
            searchBox.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }
}
