package de.example.riftkingextras.dyes.utils

import com.mojang.blaze3d.platform.InputConstants

/**
 * Credits: Feesh
 */
object InputUtils {

    fun unboundKey(): Int = InputConstants.UNKNOWN.value

    fun keyType(): InputConstants.Type {
        return de.example.riftkingextras.compat.Input.KEYBOARD

    }

    fun isLeftMouseButton(button: Int): Boolean = button == InputConstants.MOUSE_BUTTON_LEFT

    fun isRightMouseButton(button: Int): Boolean = button == InputConstants.MOUSE_BUTTON_RIGHT

    fun isTabKey(keyCode: Int): Boolean = keyCode == InputConstants.KEY_TAB

    fun isZeroKey(keyCode: Int): Boolean = keyCode == InputConstants.KEY_0

}
