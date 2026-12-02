package de.example.riftkingextras.mixin;

import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Access to the message lists of the chat (RKE chat features). */
@Mixin(ChatComponent.class)
public interface ChatComponentAccessor {
    @Accessor("allMessages")
    List<GuiMessage> rke$all();

    @Accessor("trimmedMessages")
    List<GuiMessage.Line> rke$trimmed();

    @Accessor("chatScrollbarPos")
    int rke$scroll();

    @Invoker("refreshTrimmedMessages")
    void rke$refresh();

    @Invoker("addMessage")
    void rke$add(Component content, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag);
}
