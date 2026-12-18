package de.example.riftkingextras;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Screenshot gallery (/mc screenshots): your newest screenshots as thumbnails; click one to view it big, arrow keys
 * to flip through, Delete to remove it, the button at the top opens the folder.
 */
public class ScreenshotGallery extends Screen {
    private final Screen parent;
    private final List<Path> files = new ArrayList<>();
    private final Map<Path, Identifier> loaded = new HashMap<>();
    private final Map<Path, int[]> sizes = new HashMap<>();
    private int open = -1;
    private float scroll = 0;
    private static final int MAX = 60;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(ZoneId.systemDefault());

    public ScreenshotGallery(Screen parent) {
        super(Component.literal("Screenshots"));
        this.parent = parent;
        Path dir = net.minecraft.client.Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
        try (Stream<Path> s = Files.exists(dir) ? Files.list(dir) : Stream.empty()) {
            s.filter(p -> p.toString().toLowerCase().endsWith(".png"))
                    .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
                    .limit(MAX).forEach(files::add);
        } catch (Exception ignored) {
        }
    }

    private Identifier texture(Path p) {
        Identifier id = loaded.get(p);
        if (id != null) return id;
        if (loaded.size() >= MAX) return null;
        try (InputStream in = Files.newInputStream(p)) {
            NativeImage full = NativeImage.read(in);
            // thumbnails are kept small (memory); the big view uses the same picture scaled up
            int f = Math.max(1, (int) Math.ceil(full.getWidth() / 480.0));
            NativeImage img = new NativeImage(Math.max(1, full.getWidth() / f), Math.max(1, full.getHeight() / f), false);
            for (int y = 0; y < img.getHeight(); y++)
                for (int x = 0; x < img.getWidth(); x++) img.setPixel(x, y, full.getPixel(x * f, y * f));
            full.close();
            sizes.put(p, new int[]{img.getWidth(), img.getHeight()});
            id = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "gallery/" + Integer.toHexString(p.toString().hashCode()) + "_" + loaded.size());
            de.example.riftkingextras.compat.Textures.register(id, img, () -> "MelonClient screenshot");
            loaded.put(p, id);
            return id;
        } catch (Exception e) {
            loaded.put(p, null);
            return null;
        }
    }

    @Override
    public void removed() {
        for (Identifier id : loaded.values()) if (id != null) de.example.riftkingextras.compat.Textures.release(id);
        loaded.clear();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) { int mx = g.mouseX(); int my = g.mouseY(); float delta = g.partialTicks();
        super.extractBackground(g);
        Font font = this.font;
        int accent = Theme.accent();
        int pw = this.width - 30, ph = this.height - 30, px = 15, py = 15;
        ClientSettingsScreen.fillRound(g, px, py, px + pw, py + ph, 8, 0xE005080A);
        ClientSettingsScreen.outlineRound(g, px, py, px + pw, py + ph, 8, 0x40FFFFFF);
        g.text(font, "SCREENSHOTS", px + 12, py + 9, accent, false);
        String folder = "[Open folder]";
        g.text(font, folder, px + pw - 12 - font.width(folder), py + 9, 0xFFB8C0C6, false);
        if (files.isEmpty()) {
            g.text(font, "No screenshots yet. Press F2 in game to take one.", px + 12, py + 30, 0xFF8A949B, false);
            return;
        }
        if (open >= 0) {
            Path p = files.get(open);
            Identifier tex = texture(p);
            int[] sz = sizes.getOrDefault(p, new int[]{16, 9});
            int aw = pw - 24, ah = ph - 50;
            float k = Math.min(aw / (float) sz[0], ah / (float) sz[1]);
            int w = Math.round(sz[0] * k), h = Math.round(sz[1] * k);
            int x = px + (pw - w) / 2, y = py + 24 + (ah - h) / 2;
            if (tex != null) g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, tex, x, y, 0f, 0f, w, h, sz[0], sz[1], sz[0], sz[1]);
            String info = p.getFileName() + "  -  " + FMT.format(Instant.ofEpochMilli(p.toFile().lastModified())) + "   (" + (open + 1) + "/" + files.size() + ")   ← →  Del  Esc";
            g.text(font, info, px + pw / 2 - font.width(info) / 2, py + ph - 16, 0xFFB8C0C6, false);
            return;
        }
        int cols = Math.max(1, (pw - 20) / 130), tw = (pw - 20 - (cols - 1) * 8) / cols, th = tw * 9 / 16;
        int top = py + 26;
        g.enableScissor(px + 4, top, px + pw - 4, py + ph - 6);
        for (int i = 0; i < files.size(); i++) {
            int x = px + 10 + (i % cols) * (tw + 8), y = top + (i / cols) * (th + 8) - Math.round(scroll);
            if (y > py + ph || y + th < top) continue;
            Path p = files.get(i);
            Identifier tex = texture(p);
            int[] sz = sizes.getOrDefault(p, new int[]{16, 9});
            g.fill(x - 1, y - 1, x + tw + 1, y + th + 1, mx >= x && mx < x + tw && my >= y && my < y + th ? accent : 0x40FFFFFF);
            if (tex != null) g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, tex, x, y, 0f, 0f, tw, th, sz[0], sz[1], sz[0], sz[1]);
            else g.fill(x, y, x + tw, y + th, 0xFF202020);
        }
        g.disableScissor();
        int rows = (files.size() + cols - 1) / cols;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows * (th + 8) - (ph - 32))));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int pw = this.width - 30, ph = this.height - 30, px = 15, py = 15;
        double mx = event.x(), my = event.y();
        if (my >= py + 5 && my <= py + 20 && mx >= px + pw - 12 - this.font.width("[Open folder]")) {
            de.example.riftkingextras.compat.Input.openPath(this.minecraft.gameDirectory.toPath().resolve("screenshots"));
            return true;
        }
        if (open >= 0) {
            open = -1;
            return true;
        }
        int cols = Math.max(1, (pw - 20) / 130), tw = (pw - 20 - (cols - 1) * 8) / cols, th = tw * 9 / 16;
        int top = py + 26;
        for (int i = 0; i < files.size(); i++) {
            int x = px + 10 + (i % cols) * (tw + 8), y = top + (i / cols) * (th + 8) - Math.round(scroll);
            if (mx >= x && mx < x + tw && my >= y && my < y + th && my >= top) {
                open = i;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (open >= 0) {
            int k = event.key();
            if (k == 262) { // right
                open = Math.min(files.size() - 1, open + 1);
                return true;
            }
            if (k == 263) { // left
                open = Math.max(0, open - 1);
                return true;
            }
            if (k == 261) { // delete
                try {
                    Path p = files.remove(open);
                    Files.deleteIfExists(p);
                    Identifier id = loaded.remove(p);
                    if (id != null) de.example.riftkingextras.compat.Textures.release(id);
                } catch (Exception ignored) {
                }
                if (files.isEmpty()) open = -1;
                else open = Math.min(open, files.size() - 1);
                return true;
            }
            if (k == 256) {
                open = -1;
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll -= (float) dy * 30;
        return true;
    }
}
