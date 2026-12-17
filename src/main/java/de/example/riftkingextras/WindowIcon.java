package de.example.riftkingextras;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import org.lwjgl.system.MemoryUtil;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/** Shows the MelonClient logo as the window and taskbar icon instead of the grass block (set once after the start). */
final class WindowIcon {
    private WindowIcon() {}

    private static final int[] SIZES = {16, 24, 32, 48, 64, 128, 256};
    private static boolean done = false;

    static void tick(Minecraft mc) {
        if (done) return;
        done = true;
        if (!MiscConfig.windowIcon) return;
        apply(mc);
    }

    static void apply(Minecraft mc) {
        if (System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac")) return; // macOS: the Dock shows the app
        List<ByteBuffer> buffers = new ArrayList<>();
        List<int[]> dims = new ArrayList<>();
        try {
            for (int size : SIZES) {
                try (InputStream in = WindowIcon.class.getResourceAsStream("/assets/riftkingextras/icons/icon_" + size + ".png")) {
                    if (in == null) continue;
                    try (NativeImage img = NativeImage.read(in)) {
                        int w = img.getWidth(), h = img.getHeight();
                        ByteBuffer buf = MemoryUtil.memAlloc(w * h * 4);
                        for (int y = 0; y < h; y++) {
                            for (int x = 0; x < w; x++) {
                                int argb = img.getPixel(x, y);
                                buf.put((byte) (argb >> 16)).put((byte) (argb >> 8)).put((byte) argb).put((byte) (argb >>> 24));
                            }
                        }
                        buf.flip();
                        buffers.add(buf);
                        dims.add(new int[]{w, h});
                    }
                }
            }
            if (buffers.isEmpty()) return;
            de.example.riftkingextras.compat.Input.setWindowIcon(buffers, dims);
        } catch (Throwable t) {
            System.err.println("[MelonClient] window icon: " + t);
        } finally {
            for (ByteBuffer b : buffers) MemoryUtil.memFree(b);
        }
    }
}
