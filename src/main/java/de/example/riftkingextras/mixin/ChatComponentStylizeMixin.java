package de.example.riftkingextras.mixin;

import de.example.riftkingextras.StylizedChat;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Stylized chat prefixes and player names, applied when a message is added to the chat window. */
@Mixin(ChatComponent.class)
public abstract class ChatComponentStylizeMixin {
    @ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private Component riftkingextras$stylize(Component message) {
        return StylizedChat.process(message);
    }
}
