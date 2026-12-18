package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Buttons around the inventory screen that run a command (like the inventory buttons of Skysoft). In edit mode every
 * free place shows a "+": a click edits a button, dragging or the arrow keys move it, the mouse wheel resizes it and R
 * resets it.
 */
final class InvButtons {
    static final int SIZE = 20, STEP = 22;
    static final int[] BACKGROUNDS = {0, 0xFF2B2B2B, 0xFF1E3A5F, 0xFF1F4A2A, 0xFF5C3A12, 0xFF3D1F5C, 0xFF5A1E22, 0xFF0F4A4A};
    static final String[] BACKGROUND_NAMES = {"RiftKing", "Dark", "Blue", "Green", "Orange", "Purple", "Red", "Teal"};

    static boolean editMode = false;
    private static String dragging = null;
    private static double dragStartX, dragStartY;
    private static int dragDx, dragDy;
    private static boolean dragged = false;
    private static String hovered = null;
    private static final Map<String, ItemStack> ICONS = new HashMap<>();

    private InvButtons() {}

    /** Every place around the inventory panel (w x h): 8 above, 8 below, 8 left, 8 right. */
    static List<String> slots() {
        List<String> out = new ArrayList<>();
        for (String side : new String[]{"top", "bottom", "left", "right"}) for (int i = 0; i < 8; i++) out.add(side + i);
        return out;
    }

    /** The top left corner of a place, relative to the panel. */
    static int[] base(String slot, int w, int h) {
        String side = slot.replaceAll("\\d", "");
        int i = Integer.parseInt(slot.replaceAll("\\D", ""));
        int across = (w - (8 * STEP - 2)) / 2;   // the row is centered on the panel
        int down = (h - (8 * STEP - 2)) / 2;
        return switch (side) {
            case "top" -> new int[]{across + i * STEP, -SIZE - 4};
            case "bottom" -> new int[]{across + i * STEP, h + 4};
            case "left" -> new int[]{-SIZE - 4, down + i * STEP};
            default -> new int[]{w + 4, down + i * STEP};
        };
    }

    private static int[] box(InvButtonsConfig.Button b, String slot, int left, int top, int w, int h) {
        int[] p = base(slot, w, h);
        float scale = b == null ? 1f : b.scale;
        int size = Math.round(SIZE * scale);
        int x = left + p[0] + (b == null ? 0 : b.dx) - (size - SIZE) / 2;
        int y = top + p[1] + (b == null ? 0 : b.dy) - (size - SIZE) / 2;
        if (b != null && b.slot.equals(dragging)) {
            x += dragDx;
            y += dragDy;
        }
        return new int[]{x, y, size};
    }

    static ItemStack icon(InvButtonsConfig.Button b) {
        String key = !b.iconPlayer.isEmpty() ? "player:" + b.iconPlayer
                : b.iconStack.isEmpty() ? "item:" + b.iconItem : "stack:" + b.iconStack.hashCode();
        ItemStack cached = ICONS.get(key);
        if (cached != null) return cached;
        ItemStack stack = ItemStack.EMPTY;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (!b.iconPlayer.isEmpty()) {
                stack = playerHead(b.iconPlayer);
            } else if (!b.iconStack.isEmpty() && mc.level != null) {
                stack = EquipmentStore.decode(b.iconStack, mc.level.registryAccess());
            } else if (!b.iconItem.isEmpty()) {
                Identifier id = Identifier.tryParse(b.iconItem);
                if (id != null) stack = new ItemStack(BuiltInRegistries.ITEM.getValue(id));
            }
        } catch (RuntimeException ignored) {
            // no icon
        }
        if (ICONS.size() > 64) ICONS.clear();
        ICONS.put(key, stack);
        return stack;
    }

    /** The head of a player; Minecraft loads the skin by the name (same way as Skysoft's inventory buttons). */
    static ItemStack playerHead(String name) {
        ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
        stack.set(DataComponents.PROFILE, ResolvableProfile.createUnresolved(name));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name + "'s Head"));
        return stack;
    }

    static void forgetIcons() {
        ICONS.clear();
    }

    // ------------------------------------------------------------------ drawing

    static void render(GuiGraphicsExtractor g, Font font, int left, int top, int w, int h, int mouseX, int mouseY) {
        if (!InvButtonsConfig.enabled) return;
        hovered = null;
        for (String slot : slots()) {
            InvButtonsConfig.Button b = InvButtonsConfig.at(slot);
            if (b == null && !editMode) continue;
            int[] r = box(b, slot, left, top, w, h);
            boolean over = mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= r[1] && mouseY < r[1] + r[2];
            if (over) hovered = slot;
            drawBackground(g, r[0], r[1], r[2], b == null ? 0 : b.background, over, b == null);
            if (b == null) {
                int c = r[0] + r[2] / 2, m = r[1] + r[2] / 2;
                TrackerHud.rect(g, c - 3, m, c + 4, m + 1, over ? 0xFFFFFFFF : 0xFF9A90B0);
                TrackerHud.rect(g, c, m - 3, c + 1, m + 4, over ? 0xFFFFFFFF : 0xFF9A90B0);
                continue;
            }
            ItemStack stack = icon(b);
            if (!stack.isEmpty()) {
                Matrix3x2fStack pose = g.pose();
                pose.pushMatrix();
                float s = r[2] / (float) SIZE;
                pose.translate(r[0] + 2 * s, r[1] + 2 * s);
                pose.scale(s, s);
                g.item(stack, 0, 0);
                pose.popMatrix();
            } else {
                String text = b.command.isEmpty() ? "?" : b.command.substring(0, 1).toUpperCase();
                g.text(font, text, r[0] + (r[2] - font.width(text)) / 2, r[1] + (r[2] - 8) / 2, 0xFFFFFFFF, true);
            }
        }
        if (hovered != null && dragging == null) tooltip(g, font, InvButtonsConfig.at(hovered), mouseX, mouseY);
    }

    private static void drawBackground(GuiGraphicsExtractor g, int x, int y, int size, int background, boolean over, boolean empty) {
        if (empty) {
            TrackerHud.rrect(g, x, y, x + size, y + size, over ? 0xC02A2533 : 0x90181820);
            TrackerHud.border(g, x, y, x + size, y + size, over ? Theme.tint(0xFFB060FF) : 0x553A3150);
            return;
        }
        if (background <= 0 || background >= BACKGROUNDS.length) { // RiftKing: dark rounded panel with a purple edge
            TrackerHud.rrect(g, x, y, x + size, y + size, over ? 0xF03A3150 : 0xF02A2533);
            TrackerHud.border(g, x, y, x + size, y + size, over ? Theme.tint(0xFFD9C8FF) : 0xFF5B4B7A);
            if (over) TrackerHud.rect(g, x + 2, y + size - 2, x + size - 2, y + size - 1, Theme.tint(0xFFB060FF));
            return;
        }
        int c = BACKGROUNDS[background];
        TrackerHud.rect(g, x, y, x + size, y + size, over ? lighter(c, 0.25f) : c);
        TrackerHud.rect(g, x, y, x + size, y + 2, lighter(c, 0.35f));                    // light top edge
        TrackerHud.border(g, x, y, x + size, y + size, over ? 0xFFFFFFFF : lighter(c, 0.5f));
    }

    private static int lighter(int c, float t) {
        int r = (c >> 16) & 255, gr = (c >> 8) & 255, b = c & 255;
        r += Math.round((255 - r) * t);
        gr += Math.round((255 - gr) * t);
        b += Math.round((255 - b) * t);
        return 0xFF000000 | (r << 16) | (gr << 8) | b;
    }

    private static void tooltip(GuiGraphicsExtractor g, Font font, InvButtonsConfig.Button b, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        if (b == null) {
            lines.add(Component.literal("§7Empty place"));
            lines.add(Component.literal("§eLeft-click §7to add a button"));
        } else {
            lines.add(Component.literal("§7Command: §f/" + b.command));
            if (editMode) {
                lines.add(Component.literal(String.format(java.util.Locale.US, "§7Scale: §6%.2f", b.scale)));
                lines.add(Component.literal("§7Key: §6" + CommandKeybinds.keyName(b.key, 0)));
                lines.add(Component.literal("§eLeft-click §7to edit"));
                lines.add(Component.literal("§eLeft-click drag §7to move"));
                lines.add(Component.literal("§eArrow keys §7to move one pixel"));
                lines.add(Component.literal("§eScroll wheel §7to resize"));
                lines.add(Component.literal("§eR §7to reset"));
            }
        }
        g.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
    }

    // ------------------------------------------------------------------ input

    private static void run(InvButtonsConfig.Button b) {
        CommandKeybinds.run(b.command);
    }

    /** A click; true if a button took it. In edit mode, a click on a place opens its editor (on release). */
    static boolean click(double mx, double my, int button, int left, int top, int w, int h) {
        if (!InvButtonsConfig.enabled || button != 0) return false;
        for (String slot : slots()) {
            InvButtonsConfig.Button b = InvButtonsConfig.at(slot);
            if (b == null && !editMode) continue;
            int[] r = box(b, slot, left, top, w, h);
            if (mx < r[0] || mx >= r[0] + r[2] || my < r[1] || my >= r[1] + r[2]) continue;
            if (!editMode) {
                run(b);
            } else {
                dragging = slot;
                dragStartX = mx;
                dragStartY = my;
                dragDx = dragDy = 0;
                dragged = false;
            }
            return true;
        }
        return false;
    }

    static boolean drag(double mx, double my) {
        if (dragging == null) return false;
        if (InvButtonsConfig.at(dragging) == null) return true; // an empty place does not move
        dragDx = (int) Math.round(mx - dragStartX);
        dragDy = (int) Math.round(my - dragStartY);
        if (Math.abs(dragDx) + Math.abs(dragDy) > 2) dragged = true;
        return true;
    }

    /** Mouse released: a drag moves the button, a plain click opens the editor. */
    static boolean release(Minecraft mc) {
        if (dragging == null) return false;
        String slot = dragging;
        InvButtonsConfig.Button b = InvButtonsConfig.at(slot);
        dragging = null;
        if (dragged && b != null) {
            b.dx += dragDx;
            b.dy += dragDy;
            InvButtonsConfig.save();
        } else {
            mc.gui.setScreen(new InvButtonPage(mc.gui.screen(), slot));
        }
        dragDx = dragDy = 0;
        return true;
    }

    static boolean scroll(double amount) {
        if (!editMode || hovered == null) return false;
        InvButtonsConfig.Button b = InvButtonsConfig.at(hovered);
        if (b == null) return false;
        b.scale = Math.max(0.5f, Math.min(2.0f, Math.round((b.scale + (amount > 0 ? 0.1f : -0.1f)) * 10) / 10f));
        InvButtonsConfig.save();
        return true;
    }

    /** Keys: in edit mode arrows move and R resets the hovered button; otherwise a button's key runs it. */
    static boolean key(int key) {
        if (!InvButtonsConfig.enabled) return false;
        if (editMode && hovered != null) {
            InvButtonsConfig.Button b = InvButtonsConfig.at(hovered);
            if (b == null) return false;
            switch (key) {
                case 262 -> b.dx++;   // right
                case 263 -> b.dx--;   // left
                case 264 -> b.dy++;   // down
                case 265 -> b.dy--;   // up
                case 82 -> {          // R
                    b.dx = 0;
                    b.dy = 0;
                    b.scale = 1.0f;
                }
                default -> {
                    return false;
                }
            }
            InvButtonsConfig.save();
            return true;
        }
        if (!editMode) {
            for (InvButtonsConfig.Button b : InvButtonsConfig.buttons) {
                if (b.key != KeybindConfig.NONE && b.key == key && !b.command.isEmpty()) {
                    run(b);
                    return true;
                }
            }
        }
        return false;
    }
}
