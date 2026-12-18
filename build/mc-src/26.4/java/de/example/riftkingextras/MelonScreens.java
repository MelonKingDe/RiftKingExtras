package de.example.riftkingextras;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.Set;

/**
 * Vanilla screens around joining a server (server list, add/edit server, direct connection, connecting, loading the
 * world, disconnected) in the look of the MelonClient main menu: the dark melon background, see-through list,
 * green outlined buttons, and on the "please wait" screens the MELON CLIENT logo.
 */
public final class MelonScreens {
    private MelonScreens() {}

    private static final Set<String> STYLED = Set.of("JoinMultiplayerScreen", "ConnectScreen", "GenericMessageScreen",
            "ProgressScreen", "DisconnectedScreen", "ManageServerScreen", "EditServerScreen", "DirectJoinServerScreen",
            "LevelLoadingScreen", "ReceivingLevelScreen");
    private static final Set<String> WAITING = Set.of("ConnectScreen", "GenericMessageScreen", "ProgressScreen",
            "LevelLoadingScreen", "ReceivingLevelScreen");
    private static final Identifier WORDMARK = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/wordmark.png");
    private static final int LINE = 0xFF1F9E5A;

    /** True if this screen gets the melon look. */
    public static boolean styled(Object screen) {
        return screen != null && MiscConfig.melonScreens && Theme.melon() && STYLED.contains(screen.getClass().getSimpleName());
    }

    /** True while the screen that is open right now gets the melon look. */
    public static boolean current() {
        return styled(Minecraft.getInstance().gui.screen());
    }

    /** True if buttons and sliders everywhere get the melon look. */
    public static boolean buttons() {
        return MiscConfig.melonButtons && Theme.melon() || current();
    }

    /** The track of a slider: like a button, with the part up to the handle lightly filled. */
    public static void sliderTrack(AbstractWidget s, GuiGraphicsExtractor g, double value) {
        int x = s.getX(), y = s.getY(), w = s.getWidth(), h = s.getHeight();
        boolean hover = s.active && (s.isHovered() || s.isFocused());
        ClientSettingsScreen.fillRound(g, x, y, x + w, y + h, 4, !s.active ? 0x50101414 : 0x70101414);
        int fx = x + (int) Math.round((w - 8) * Math.max(0, Math.min(1, value))) + 4;
        if (s.active && fx > x + 4) ClientSettingsScreen.fillRound(g, x, y, fx, y + h, 4, hover ? 0x402BD67B : 0x282BD67B);
        ClientSettingsScreen.outlineRound(g, x, y, x + w, y + h, 4, !s.active ? 0x601F9E5A : hover ? 0xFF7CFFB4 : LINE);
    }

    /** The handle of a slider: a small green bar. */
    public static void sliderHandle(AbstractWidget s, GuiGraphicsExtractor g, int x, int y, int w, int h) {
        boolean hover = s.active && (s.isHovered() || s.isFocused());
        int c = !s.active ? 0xFF1F5A3A : hover ? 0xFF7CFFB4 : 0xFF2BD67B;
        ClientSettingsScreen.fillRound(g, x + 1, y + 2, x + w - 1, y + h - 2, 2, c);
    }

    /** The background of a styled screen; replaces panorama, blur and the dirt-like menu background. */
    public static void background(Screen screen, GuiGraphicsExtractor g) {
        int w = screen.width, h = screen.height;
        RkeTitleScreen.melonBackground(g, w, h);
        if (WAITING.contains(screen.getClass().getSimpleName())) {
            int ww = Math.min(220, w - 40), wh = Math.round(ww * 96f / 943f);
            try {
                g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, WORDMARK, (w - ww) / 2, Math.max(10, h / 4 - wh), 0f, 0f, ww, wh, 943, 96, 943, 96);
            } catch (RuntimeException ignored) {
            }
        }
    }

    /** The see-through panel behind a list (server list). */
    public static void listBackground(AbstractWidget list, GuiGraphicsExtractor g) {
        int x = list.getX(), y = list.getY(), w = list.getWidth(), h = list.getHeight();
        g.fill(x, y, x + w, y + h, 0x40000000);
        g.fill(x, y, x + w, y + 1, 0x501F9E5A);
        g.fill(x, y + h - 1, x + w, y + h, 0x501F9E5A);
    }

    /** A button like on the main menu: dark, a green outline, lights up under the mouse. */
    public static void button(AbstractWidget b, GuiGraphicsExtractor g) {
        int x = b.getX(), y = b.getY(), w = b.getWidth(), h = b.getHeight();
        boolean hover = b.active && (b.isHovered() || b.isFocused());
        int fill = !b.active ? 0x50101414 : hover ? 0x402BD67B : 0x70101414;
        int line = !b.active ? 0x601F9E5A : hover ? 0xFF7CFFB4 : LINE;
        ClientSettingsScreen.fillRound(g, x, y, x + w, y + h, 4, fill);
        ClientSettingsScreen.outlineRound(g, x, y, x + w, y + h, 4, line);
    }
}
