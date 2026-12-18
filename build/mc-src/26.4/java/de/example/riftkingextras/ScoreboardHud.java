package de.example.riftkingextras;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Locale;

/** The scoreboard HUD in the RiftKingExtras style. Replaces the vanilla sidebar while it is shown. */
public final class ScoreboardHud {
    private static volatile ScoreboardModel.Snapshot snapshot = null; // live content, null = nothing to show
    private static ScoreboardModel.Snapshot demo = null;
    private static int ticks = 0;
    private static Method hudElementMethod = null;
    private static volatile String hookInfo = "not registered yet";

    private ScoreboardHud() {}

    // ---------- content ----------

    /** Called every client tick: re-reads the vanilla scoreboard a few times per second. */
    static void tick(Minecraft mc) {
        if (++ticks % 4 != 0) return;
        if (!ScoreboardConfig.enabled || mc.level == null) {
            snapshot = null;
            return;
        }
        try {
            ScoreboardReader.Board board = ScoreboardReader.read(mc);
            if (board == null) {
                snapshot = null;
                return;
            }
            boolean onSkyBlock = board.title().getString().toUpperCase(Locale.ROOT).contains("SKYBLOCK");
            if (!onSkyBlock && !ScoreboardConfig.outsideSkyBlock) {
                snapshot = null;
                return;
            }
            snapshot = ScoreboardModel.build(board.title(), board.lines());
        } catch (RuntimeException e) {
            snapshot = null; // never break the game because of a scoreboard we do not understand
        }
    }

    /** What is used to measure and preview the HUD: the live content, or a sample if there is none. */
    private static ScoreboardModel.Snapshot layoutSnapshot() {
        ScoreboardModel.Snapshot live = snapshot;
        if (live != null) return live;
        ScoreboardModel.Snapshot sample = ScoreboardModel.demo(); // rebuilt so config changes show up at once
        demo = sample;
        return sample;
    }

    static int scaledWidth() { return (int) Math.ceil(layoutSnapshot().width() * ScoreboardConfig.scale); }
    static int scaledHeight() { return (int) Math.ceil(layoutSnapshot().height() * ScoreboardConfig.scale); }

    // ---------- vanilla sidebar ----------

    /** Describes how the vanilla sidebar was hooked (shown by /mc scoreboard status). */
    static String hookInfo() {
        return hookInfo;
    }

    static void setHookInfo(String info) {
        hookInfo = info;
    }

    /** True while this HUD takes the place of the vanilla sidebar. */
    static boolean hidesVanilla() {
        if (F3Hud.hideSidebarNow()) return true;
        return ScoreboardConfig.enabled && ScoreboardConfig.hideVanilla && snapshot != null;
    }

    /**
     * Calls the original vanilla HUD element. The HudElement method is looked up by reflection, so this works
     * whatever the method is called in the current Fabric API.
     */
    static void callOriginal(HudElement original, Object graphics, Object deltaTracker) {
        try {
            if (hudElementMethod == null) {
                for (Method m : HudElement.class.getMethods()) {
                    if (Modifier.isAbstract(m.getModifiers())) {
                        hudElementMethod = m;
                        break;
                    }
                }
            }
            if (hudElementMethod != null) {
                // the draw method has (graphics, deltaTracker) up to 26.3 and (graphics) from 26.4 on
                if (hudElementMethod.getParameterCount() == 1) hudElementMethod.invoke(original, graphics);
                else hudElementMethod.invoke(original, graphics, deltaTracker);
            }
        } catch (Throwable ignored) {
            // if the vanilla element cannot be drawn, it simply stays hidden
        }
    }

    /** Lines for /mc scoreboard dump: what the mod reads from the sidebar and how it sorts each line. */
    static java.util.List<String> dump(Minecraft mc) {
        java.util.List<String> out = new java.util.ArrayList<>();
        ScoreboardReader.Board board = ScoreboardReader.read(mc);
        if (board == null) {
            out.add("No sidebar scoreboard.");
            return out;
        }
        out.add("Title: " + board.title().getString());
        int i = 1;
        for (Component line : board.lines()) {
            String raw = line.getString();
            StringBuilder shown = new StringBuilder();
            for (int k = 0; k < raw.length(); k++) {
                char c = raw.charAt(k);
                if (c >= 32 && c < 127) shown.append(c);
                else shown.append(String.format("\\u%04X", (int) c));
            }
            String plain = ScoreboardModel.plain(line);
            SbElement kind = plain.isEmpty() ? SbElement.SEPARATOR : ScoreboardModel.classify(plain);
            out.add(i++ + ": [" + (kind == null ? "OTHER" : kind.name()) + "] " + shown);
        }
        return out;
    }

    // ---------- drawing ----------

    static void render(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        ScoreboardModel.Snapshot live = snapshot;
        if (live == null || mc.player == null || !ScoreboardConfig.enabled || F3Hud.hideSidebarNow()) return;
        if (HudEditScreen.previewing(mc, HudKind.SCOREBOARD)) return; // preview instead
        if (ScoreboardConfig.hideWhenTab && mc.options.keyPlayerList.isDown()) return;
        if (ScoreboardConfig.hideWhenChat && mc.gui.screen() instanceof ChatScreen) return;
        if (ScoreboardConfig.hideWhenF3 && mc.debugEntries.isOverlayVisible()) return;

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();
        draw(graphics, HudKind.SCOREBOARD.clampX(sw, ScoreboardConfig.x), HudKind.SCOREBOARD.clampY(sh, ScoreboardConfig.y));
    }

    /** Draws the HUD with its top-left corner at (x, y), scaled by the scoreboard scale. */
    /** The melon logo in front of the title: always with the MelonClient title, otherwise when switched on. */
    static boolean logoShown() {
        return !logoTitle() && (ScoreboardConfig.melonTitle || ScoreboardConfig.showLogo);
    }

    /** The MelonClient title as the pixel logo picture (instead of text): MelonClient title in the Melon theme. */
    private static final net.minecraft.resources.Identifier TITLE_LOGO =
            net.minecraft.resources.Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/scoreboard_logo.png");
    private static final int TITLE_LOGO_W = 512, TITLE_LOGO_H = 111;
    /** Space between the logo and the panel edge. */
    private static final int TITLE_LOGO_PAD = 6;

    static boolean logoTitle() {
        return ScoreboardConfig.melonTitle && Theme.melon();
    }

    /** Height of the header (title and the accent line below it) for a board of this width. */
    static int headerHeight(int boardWidth) {
        if (!logoTitle()) return TrackerHud.HEADER_H;
        return logoHeight(boardWidth) + 8;
    }

    private static int logoWidth(int boardWidth) {
        return Math.max(20, boardWidth - 2 * TITLE_LOGO_PAD);
    }

    private static int logoHeight(int boardWidth) {
        return Math.round(logoWidth(boardWidth) * (float) TITLE_LOGO_H / TITLE_LOGO_W);
    }

    static void draw(GuiGraphicsExtractor g, int x, int y) {
        ScoreboardModel.Snapshot s = layoutSnapshot();
        float scale = ScoreboardConfig.scale;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        drawContent(g, s);
        pose.popMatrix();
    }

    /** Single place that draws a (colored) Component, in case the text method differs in a Minecraft version. */
    private static void text(GuiGraphicsExtractor g, Font font, Component text, int x, int y, boolean shadow) {
        g.text(font, text, x, y, 0xFFFFFFFF, shadow);
    }

    /** Space the crystal takes in front of the title (icon + gap). */
    static final int LOGO_W = 10;

    private static int alignedX(int mode, int boxWidth, int textWidth) {
        return switch (mode) {
            case 1 -> (boxWidth - textWidth) / 2;
            case 2 -> boxWidth - ScoreboardModel.SIDE_PAD - textWidth;
            default -> ScoreboardModel.SIDE_PAD;
        };
    }

    // ---------- pixel frame (optional): a 9-slice picture around the board, its logo is the title ----------

    private static final net.minecraft.resources.Identifier FRAME =
            net.minecraft.resources.Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/gui/scoreboard_frame.png");
    /** Texture size and the rows where the repeated middle band starts and ends. */
    private static final int FRAME_W = 836, FRAME_H = 470, FRAME_CUT_TOP = 220, FRAME_CUT_BOTTOM = 350;
    /** The inner area of the frame in texture pixels (bottom = distance from the lower texture edge). */
    private static final float FRAME_IN_L = 68f, FRAME_IN_R = 765f, FRAME_IN_T = 103f, FRAME_IN_B = 52f;

    static boolean frameOn() {
        return ScoreboardConfig.frame;
    }

    /** GUI pixels per texture pixel for a board whose lines need contentW. */
    private static float frameScale(int contentW) {
        return contentW / (FRAME_IN_R - FRAME_IN_L);
    }

    /** Whole HUD width with the frame around lines of this width. */
    static int framedWidth(int contentW) {
        return Math.round(FRAME_W * frameScale(contentW));
    }

    /** Whole HUD height with the frame around lines of this size (at least the fixed top and bottom parts). */
    static int framedHeight(int contentW, int contentH) {
        float k = frameScale(contentW);
        int h = Math.round(FRAME_IN_T * k) + contentH + Math.round(FRAME_IN_B * k);
        int min = Math.round(FRAME_CUT_TOP * k) + Math.round((FRAME_H - FRAME_CUT_BOTTOM) * k);
        return Math.max(h, min);
    }

    /** Top part (logo, lanterns), the middle band repeated as often as needed, bottom part (melons, crystal). */
    private static void drawFrame(GuiGraphicsExtractor g, int w, int h, float k) {
        int topH = Math.round(FRAME_CUT_TOP * k);
        int botH = Math.round((FRAME_H - FRAME_CUT_BOTTOM) * k);
        int bandTex = FRAME_CUT_BOTTOM - FRAME_CUT_TOP;
        int bandH = Math.max(1, Math.round(bandTex * k));
        g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, FRAME, 0, 0, 0f, 0f, w, topH, FRAME_W, FRAME_CUT_TOP, FRAME_W, FRAME_H);
        int end = h - botH;
        for (int y = topH; y < end; ) {
            int part = Math.min(bandH, end - y);
            int partTex = Math.max(1, Math.min(bandTex, Math.round(part / k)));
            g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, FRAME, 0, y, 0f, (float) FRAME_CUT_TOP, w, part, FRAME_W, partTex, FRAME_W, FRAME_H);
            y += part;
        }
        g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, FRAME, 0, end, 0f, (float) FRAME_CUT_BOTTOM, w, botH,
                FRAME_W, FRAME_H - FRAME_CUT_BOTTOM, FRAME_W, FRAME_H);
    }

    private static void drawContent(GuiGraphicsExtractor g, ScoreboardModel.Snapshot s) {
        Font font = Minecraft.getInstance().font;
        int w = s.width(), h = s.height();
        boolean shadow = ScoreboardConfig.textShadow;

        if (frameOn()) {
            float k = (float) w / FRAME_W;
            int cx = Math.round(FRAME_IN_L * k), cy = Math.round(FRAME_IN_T * k);
            int cw = Math.round((FRAME_IN_R - FRAME_IN_L) * k);
            int cb = h - Math.round(FRAME_IN_B * k);
            TrackerHud.rect(g, cx - 2, cy - 2, cx + cw + 2, cb + 2, 0xCC0E0E14); // dark panel inside the frame
            Matrix3x2fStack pose = g.pose();
            pose.pushMatrix();
            pose.translate(cx, 0);
            drawLines(g, font, s, cw, cy + ScoreboardModel.TOP, shadow);
            pose.popMatrix();
            try {
                drawFrame(g, w, h, k);
            } catch (RuntimeException ignored) {
                // no picture: the lines on the dark panel are still there
            }
            return;
        }

        int accent = ScoreboardConfig.accentArgb();
        TrackerHud.rrect(g, 0, 0, w, h, 0xCC0E0E14);   // same panel as the other HUDs
        TrackerHud.border(g, 0, 0, w, h, 0x33FFFFFF);
        GlowBorder.decorate(g, 0, 0, w, h, "scoreboard");

        // header: the logo picture, or the title (with the crystal in front if wanted), with an accent colored line below it
        int header = headerHeight(w);
        if (logoTitle()) {
            int lw = logoWidth(w), lh = logoHeight(w);
            try {
                g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, TITLE_LOGO, (w - lw) / 2, 3, 0f, 0f, lw, lh,
                        TITLE_LOGO_W, TITLE_LOGO_H, TITLE_LOGO_W, TITLE_LOGO_H);
            } catch (RuntimeException ignored) {
                // no picture: the text title instead
                text(g, font, s.title(), alignedX(1, w, font.width(s.title())), (header - 10) / 2, shadow);
            }
        } else {
            int titleW = font.width(s.title()) + (logoShown() ? LOGO_W : 0);
            int titleX = alignedX(ScoreboardConfig.titleAlign, w, titleW);
            if (logoShown()) titleX = Logo.crystal(g, titleX, 3, 9);
            text(g, font, s.title(), titleX, 4, shadow);
        }
        TrackerHud.rect(g, 6, header - 2, w - 6, header - 1, RkeColors.withAlpha(accent, 0x99));

        drawLines(g, font, s, w, header + ScoreboardModel.TOP, shadow);
    }

    /** The board lines in a box of width w, starting at y. */
    private static void drawLines(GuiGraphicsExtractor g, Font font, ScoreboardModel.Snapshot s, int w, int startY, boolean shadow) {
        int y = startY;
        for (ScoreboardModel.Line line : s.lines()) {
            if (line.separator()) {
                TrackerHud.rect(g, 8, y + 2, w - 8, y + 3, 0x22FFFFFF);
                y += ScoreboardModel.SEP_H;
            } else {
                int tw = font.width(line.text());
                text(g, font, line.text(), alignedX(ScoreboardConfig.textAlign, w, tw), y, shadow);
                y += ScoreboardModel.LINE_H + ScoreboardConfig.lineSpacing;
            }
        }
    }
}
