package de.example.riftkingextras;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Editor of one inventory button: command, key, background and icon (an item of yours or any Minecraft item). */
public class InvButtonPage extends ClientPage {
    private static final int CELL = 22, MAX_RESULTS = 70;

    private final String slot;
    private final InvButtonsConfig.Button button;
    private final boolean isNew;
    private boolean capturing = false;

    public InvButtonPage(Screen parent, String slot) {
        super(parent, "Inventory button");
        this.slot = slot;
        InvButtonsConfig.Button existing = InvButtonsConfig.at(slot);
        this.isNew = existing == null;
        this.button = existing != null ? existing : new InvButtonsConfig.Button(slot);
    }

    @Override
    protected void build() {
        field("command", "Command, e.g. storage", button.command, 120);
        field("search", "Search icons, e.g. chest, sword, ender", "", 40);
        field("player", "Player name, e.g. Technoblade", button.iconPlayer, 16);
    }

    @Override
    protected void onEnter() {
        done();
    }

    private void done() {
        String command = text("command");
        while (command.startsWith("/")) command = command.substring(1).trim();
        button.command = command;
        if (isNew && !command.isEmpty() && InvButtonsConfig.at(slot) == null) InvButtonsConfig.buttons.add(button);
        InvButtonsConfig.save();
        InvButtons.forgetIcons();
        back();
    }

    private void clear() {
        InvButtonsConfig.buttons.remove(button);
        InvButtonsConfig.save();
        InvButtons.forgetIcons();
        back();
    }

    /** Back to the inventory (a new one, so its slots are laid out again). */
    private void back() {
        CommandKeybinds.capturing = false;
        if (parent instanceof RiftInventoryScreen && this.minecraft.player != null) {
            this.minecraft.gui.setScreen(new RiftInventoryScreen(this.minecraft.player));
        } else {
            this.minecraft.gui.setScreen(parent);
        }
    }

    @Override
    public void onClose() {
        back(); // Back / Escape keep the button as it was (Done saves)
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (capturing) {
            button.key = event.key() == 256 ? KeybindConfig.NONE : event.key();
            capturing = false;
            CommandKeybinds.capturing = false;
            ok("Key: " + CommandKeybinds.keyName(button.key, 0));
            return true;
        }
        return super.keyPressed(event);
    }

    // ------------------------------------------------------------------ icons

    private record Choice(ItemStack stack, String itemId, String encoded) {}

    private List<Choice> choices(String query) {
        List<Choice> out = new ArrayList<>();
        String q = query.toLowerCase(Locale.ROOT);
        // your own items first: SkyBlock items keep their own texture
        if (this.minecraft.player != null && this.minecraft.level != null) {
            var inv = this.minecraft.player.getInventory();
            List<String> seen = new ArrayList<>();
            for (int i = 0; i < 36; i++) {
                ItemStack st = inv.getItem(i);
                if (st.isEmpty()) continue;
                String name = ScoreboardModel.plain(st.getHoverName());
                if (!q.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(q)) continue;
                if (seen.contains(name)) continue;
                seen.add(name);
                ItemStack one = st.copy();
                one.setCount(1);
                out.add(new Choice(one, "", EquipmentStore.encode(one, this.minecraft.level.registryAccess())));
            }
        }
        // then every Minecraft item
        for (Item item : BuiltInRegistries.ITEM) {
            if (out.size() >= MAX_RESULTS) break;
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            if (id.equals("minecraft:air")) continue;
            if (!q.isEmpty() && !id.contains(q.replace(' ', '_'))) continue;
            out.add(new Choice(new ItemStack(item), id, ""));
        }
        return out;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected int drawRows(GuiGraphicsExtractor g, int x0, int x1, int y, int mouseX, int mouseY) {
        int start = y;
        label(g, "Place: " + slot, x0 + 2, y, TrackerHud.MUTED);
        y += 14;

        y += heading(g, "Command", x0, y);
        card(g, x0, x1, y, 24);
        fieldAt("command", x0 + 6, y + 4, x1 - x0 - 12);
        y += 30;

        y += heading(g, "Key (pressed while the inventory is open)", x0, y);
        card(g, x0, x1, y, 24);
        String keyText = capturing ? "> press a key <" : CommandKeybinds.keyName(button.key, 0);
        button(g, x0 + 6, y + 4, x1 - x0 - 12, keyText, mouseX, mouseY, true, () -> {
            capturing = true;
            CommandKeybinds.capturing = true;
            if (getFocused() != null) setFocused(null);
        });
        y += 30;

        y += heading(g, "Background", x0, y);
        card(g, x0, x1, y, 30);
        int sx = x0 + 8;
        for (int i = 0; i < InvButtons.BACKGROUNDS.length; i++) {
            final int index = i;
            int bx = sx + i * 26, by = y + 5;
            if (i == 0) {
                TrackerHud.rrect(g, bx, by, bx + 20, by + 20, 0xF02A2533);
                TrackerHud.border(g, bx, by, bx + 20, by + 20, Theme.tint(0xFFB060FF));
            } else {
                TrackerHud.rect(g, bx, by, bx + 20, by + 20, InvButtons.BACKGROUNDS[i]);
                TrackerHud.border(g, bx, by, bx + 20, by + 20, 0x66FFFFFF);
            }
            if (button.background == i) TrackerHud.border(g, bx - 2, by - 2, bx + 22, by + 22, 0xFF55FFFF);
            hit(bx, by, 20, 20, () -> button.background = index);
        }
        label(g, InvButtons.BACKGROUND_NAMES[Math.max(0, Math.min(InvButtons.BACKGROUND_NAMES.length - 1, button.background))],
                sx + InvButtons.BACKGROUNDS.length * 26 + 4, y + 11, 0xFFFFFFFF);
        y += 36;

        // the selected icon
        y += heading(g, "Selected icon", x0, y);
        card(g, x0, x1, y, 24);
        ItemStack current = InvButtons.icon(button);
        if (!current.isEmpty()) {
            g.item(current, x0 + 6, y + 4);
            label(g, ellipsize(ScoreboardModel.plain(current.getHoverName()), x1 - x0 - 90), x0 + 28, y + 8, 0xFFFFFFFF);
            buttonRight(g, x1 - 6, y + 4, "No icon", mouseX, mouseY, () -> {
                button.iconItem = "";
                button.iconStack = "";
                button.iconPlayer = "";
                InvButtons.forgetIcons();
            });
        } else {
            label(g, "No icon selected (the first letter is shown)", x0 + 8, y + 8, TrackerHud.MUTED);
        }
        y += 30;

        y += heading(g, "Player head (the skin loads by the name)", x0, y);
        card(g, x0, x1, y, 24);
        int useX = buttonRight(g, x1 - 6, y + 4, "Use head", mouseX, mouseY, () -> {
            String name = text("player");
            if (!name.matches("[A-Za-z0-9_]{1,16}")) {
                error("Invalid player name (letters, digits or _).");
                return;
            }
            button.iconPlayer = name;
            button.iconItem = "";
            button.iconStack = "";
            InvButtons.forgetIcons();
            ok("Icon: " + name + "'s head");
        });
        fieldAt("player", x0 + 6, y + 4, useX - 6 - (x0 + 6));
        y += 30;

        y += heading(g, "Icon search (your items first)", x0, y);
        card(g, x0, x1, y, 24);
        fieldAt("search", x0 + 6, y + 4, x1 - x0 - 12);
        y += 28;

        List<Choice> list = choices(text("search"));
        int cols = Math.max(1, (x1 - x0 - 8) / CELL);
        int rows = (list.size() + cols - 1) / cols;
        card(g, x0, x1, y, rows * CELL + 8);
        for (int i = 0; i < list.size(); i++) {
            Choice c = list.get(i);
            int cx = x0 + 4 + (i % cols) * CELL, cy = y + 4 + (i / cols) * CELL;
            boolean over = inside(mouseX, mouseY, cx, cy, CELL - 2, CELL - 2) && inView(mouseY);
            TrackerHud.rrect(g, cx, cy, cx + CELL - 2, cy + CELL - 2, over ? 0xFF3A3150 : 0xFF1E1A28);
            if (over) TrackerHud.border(g, cx, cy, cx + CELL - 2, cy + CELL - 2, Theme.tint(ACCENT));
            g.item(c.stack(), cx + 2, cy + 2);
            hit(cx, cy, CELL - 2, CELL - 2, () -> {
                button.iconItem = c.itemId();
                button.iconStack = c.encoded();
                button.iconPlayer = "";
                InvButtons.forgetIcons();
            });
        }
        y += rows * CELL + 14;

        card(g, x0, x1, y, 24);
        button(g, x0 + 6, y + 4, 90, isNew ? "Cancel" : "Clear", mouseX, mouseY, true, isNew ? this::back : this::clear);
        buttonRight(g, x1 - 6, y + 4, "Done", mouseX, mouseY, this::done);
        y += 30;
        return y - start;
    }
}
