package de.example.riftkingextras.doomscroll.platform;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;

final class Mc26Shim {

	private static CursorType cursorNwse;
	private static CursorType cursorNesw;

	private Mc26Shim() {
	}

	static Screen currentScreen(Minecraft mc) {
		return mc.gui.screen();
	}

	static void setScreen(Minecraft mc, Screen screen) {
		mc.gui.setScreen(screen);
	}

	static boolean isHudHidden(Minecraft mc) {
		return mc.gui.hud.isHidden();
	}

	static int scancode(KeyEvent event) {
		//#if MC >= 26.3
		//$ return event.keycode();
		//#else
		return event.scancode();
		//#endif
	}

	static CursorType resizeNwseCursor() {
		if (cursorNwse == null) {
			cursorNwse = CursorType.createStandardCursor(de.example.riftkingextras.compat.Input.resizeCursorId(true), "doomscrolling_nwse", CursorTypes.RESIZE_ALL);
		}
		return cursorNwse;
	}

	static CursorType resizeNeswCursor() {
		if (cursorNesw == null) {
			cursorNesw = CursorType.createStandardCursor(de.example.riftkingextras.compat.Input.resizeCursorId(false), "doomscrolling_nesw", CursorTypes.RESIZE_ALL);
		}
		return cursorNesw;
	}
}
