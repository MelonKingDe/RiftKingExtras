package de.example.riftkingextras.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/**
 * Keyboard, mouse, cursor and "open in the system" calls for every Minecraft version.
 * 26.2 runs on GLFW, from 26.3 on Minecraft uses SDL3; the rest of the mod only talks to this class.
 * Key numbers are always InputConstants.KEY_* of the running version.
 */
public final class Input {
    private Input() {}

    /** The key type for new KeyMappings ("keyboard"). */
    //#if MC >= 26.3
    public static final InputConstants.Type KEYBOARD = InputConstants.Type.KEYBOARD;
    //#else
    //$ public static final InputConstants.Type KEYBOARD = InputConstants.Type.KEYSYM;
    //#endif

    public static boolean keyDown(int key) {
        try {
            //#if MC >= 26.3
            return InputConstants.isKeyDown(key);
            //#else
            //$ return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key);
            //#endif
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static boolean shiftDown() {
        return keyDown(InputConstants.KEY_LSHIFT) || keyDown(InputConstants.KEY_RSHIFT);
    }

    public static boolean ctrlDown() {
        return keyDown(InputConstants.KEY_LCONTROL) || keyDown(InputConstants.KEY_RCONTROL);
    }

    public static boolean altDown() {
        return keyDown(InputConstants.KEY_LALT) || keyDown(InputConstants.KEY_RALT);
    }

    /** Mouse button in GLFW numbering: 0 left, 1 right, 2 middle, 3/4 side buttons. */
    public static boolean mouseDown(int button) {
        try {
            //#if MC >= 26.3
            int sdl = switch (button) { case 0 -> 1; case 1 -> 3; case 2 -> 2; default -> button + 1; };
            int state = org.lwjgl.sdl.SDLMouse.SDL_GetMouseState((java.nio.FloatBuffer) null, (java.nio.FloatBuffer) null);
            return (state & (1 << (sdl - 1))) != 0;
            //#else
            //$ return org.lwjgl.glfw.GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().handle(), button)
                    //$ == org.lwjgl.glfw.GLFW.GLFW_PRESS;
            //#endif
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** Cursor position in window coordinates, or null. */
    public static double[] cursor() {
        try {
            //#if MC >= 26.4
            //$ try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
            //$     java.nio.FloatBuffer x = stack.mallocFloat(1), y = stack.mallocFloat(1);
            //$     org.lwjgl.sdl.SDLMouse.SDL_GetMouseState(x, y);
            //$     return new double[]{x.get(0), y.get(0)};
            //$ }
            //#elif MC >= 26.3
            var mh = Minecraft.getInstance().mouseHandler;
            return new double[]{mh.xpos(), mh.ypos()};
            //#else
            //$ double[] x = new double[1], y = new double[1];
            //$ org.lwjgl.glfw.GLFW.glfwGetCursorPos(Minecraft.getInstance().getWindow().handle(), x, y);
            //$ return new double[]{x[0], y[0]};
            //#endif
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** Cursor x in window coordinates (0 if unknown). */
    public static double cursorX() {
        double[] c = cursor();
        return c == null ? 0 : c[0];
    }

    public static double cursorY() {
        double[] c = cursor();
        return c == null ? 0 : c[1];
    }

    public static void setCursor(double x, double y) {
        try {
            //#if MC >= 26.3
            org.lwjgl.sdl.SDLMouse.SDL_WarpMouseInWindow(Minecraft.getInstance().getWindow().handle(), (float) x, (float) y);
            //#else
            //$ org.lwjgl.glfw.GLFW.glfwSetCursorPos(Minecraft.getInstance().getWindow().handle(), x, y);
            //#endif
        } catch (RuntimeException | LinkageError ignored) {
        }
    }

    /** Opens a web link in the browser. */
    public static void openUri(String uri) {
        try {
            //#if MC >= 26.3
            org.lwjgl.sdl.SDLMisc.SDL_OpenURL(uri);
            //#else
            //$ de.example.riftkingextras.compat.Input.openUri(uri);
            //#endif
        } catch (RuntimeException | LinkageError e) {
            System.err.println("[MelonClient] could not open " + uri + ": " + e);
        }
    }

    /** Opens a folder or file with the system. */
    public static void openPath(java.nio.file.Path path) {
        try {
            //#if MC >= 26.3
            org.lwjgl.sdl.SDLMisc.SDL_OpenURL(path.toUri().toString());
            //#else
            //$ de.example.riftkingextras.compat.Input.openPath(path);
            //#endif
        } catch (RuntimeException | LinkageError e) {
            System.err.println("[MelonClient] could not open " + path + ": " + e);
        }
    }

    /** System resize cursors for the doomscroll window corners: true = "\" diagonal, false = "/". */
    public static int resizeCursorId(boolean nwse) {
        //#if MC >= 26.3
        return nwse ? org.lwjgl.sdl.SDLMouse.SDL_SYSTEM_CURSOR_NWSE_RESIZE : org.lwjgl.sdl.SDLMouse.SDL_SYSTEM_CURSOR_NESW_RESIZE;
        //#else
        //$ return nwse ? org.lwjgl.glfw.GLFW.GLFW_RESIZE_NWSE_CURSOR : org.lwjgl.glfw.GLFW.GLFW_RESIZE_NESW_CURSOR;
        //#endif
    }

    /** Sets the window icon from RGBA images (r,g,b,a bytes per pixel). */
    public static void setWindowIcon(java.util.List<java.nio.ByteBuffer> pixels, java.util.List<int[]> sizes) {
        long window = Minecraft.getInstance().getWindow().handle();
        //#if MC >= 26.3
        // SDL takes one picture and scales it itself: use the biggest
        int best = 0;
        for (int i = 1; i < sizes.size(); i++) if (sizes.get(i)[0] > sizes.get(best)[0]) best = i;
        int w = sizes.get(best)[0], h = sizes.get(best)[1];
        var surface = org.lwjgl.sdl.SDLSurface.SDL_CreateSurfaceFrom(w, h, org.lwjgl.sdl.SDLPixels.SDL_PIXELFORMAT_RGBA32, pixels.get(best), w * 4);
        if (surface == null) return;
        try {
            org.lwjgl.sdl.SDLVideo.SDL_SetWindowIcon(window, surface);
        } finally {
            org.lwjgl.sdl.SDLSurface.SDL_DestroySurface(surface);
        }
        //#else
        //$ org.lwjgl.glfw.GLFWImage.Buffer images = org.lwjgl.glfw.GLFWImage.malloc(pixels.size());
        //$ try {
            //$ for (int i = 0; i < pixels.size(); i++) {
                //$ images.position(i);
                //$ images.width(sizes.get(i)[0]);
                //$ images.height(sizes.get(i)[1]);
                //$ images.pixels(pixels.get(i));
            //$ }
            //$ images.position(0);
            //$ org.lwjgl.glfw.GLFW.glfwSetWindowIcon(window, images);
        //$ } finally {
            //$ images.free();
        //$ }
        //#endif
    }
}
