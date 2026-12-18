package de.example.riftkingextras.mixin;

import de.example.riftkingextras.chat.ChatCore;
import de.example.riftkingextras.chat.ChatSettings;
import de.example.riftkingextras.chat.ChatUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The RKE chat features in the vanilla chat window (see the chat package). */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    private static final String ADD = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V";
    private static final String RENDER = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V";
    private static final String RENDER_INNER = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V";

    @Inject(method = ADD, at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$addMessage(Component content, MessageSignature sig, GuiMessageSource source, GuiMessageTag tag, CallbackInfo ci) {
        try {
            if (ChatCore.onAdd((ChatComponentAccessor) (Object) this, content, sig, source, tag)) ci.cancel();
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "addMessageToDisplayQueue", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$display(GuiMessage message, CallbackInfo ci) {
        try {
            if (!ChatCore.visible(message)) {
                ci.cancel();
                return;
            }
        } catch (Throwable ignored) {
        }
        if (ChatCore.adding) ChatUi.onNewVisibleMessage();
    }

    @ModifyConstant(method = "addMessageToQueue", constant = @Constant(intValue = 100), require = 0)
    private int riftkingextras$history(int value) {
        return ChatSettings.d.longerHistory ? ChatSettings.d.historySize : value;
    }

    @ModifyConstant(method = "addMessageToDisplayQueue", constant = @Constant(intValue = 100), require = 0)
    private int riftkingextras$historyLines(int value) {
        return ChatSettings.d.longerHistory ? ChatSettings.d.historySize * 3 : value;
    }

    @Inject(method = "clearMessages", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$keep(boolean clearHistory, CallbackInfo ci) {
        if (ChatCore.disconnecting && ChatSettings.d.keepWhenLeaving) ci.cancel();
    }

    @Inject(method = "getWidth()I", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$width(CallbackInfoReturnable<Integer> cir) {
        if (ChatSettings.d.mainWidth > 0) cir.setReturnValue(ChatSettings.d.mainWidth);
    }

    @Inject(method = "isChatFocused", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$peekFocus(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && ChatUi.peeking()) cir.setReturnValue(true);
    }

    @ModifyVariable(method = RENDER_INNER, at = @At("HEAD"), argsOnly = true, require = 0)
    private ChatComponent.DisplayMode riftkingextras$peekMode(ChatComponent.DisplayMode mode) {
        ChatUi.startPass();
        return mode == ChatComponent.DisplayMode.BACKGROUND && ChatUi.peeking() ? ChatComponent.DisplayMode.FOREGROUND : mode;
    }

    @Inject(method = RENDER, at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;pushMatrix()Lorg/joml/Matrix3x2fStack;", shift = At.Shift.AFTER), require = 0)
    private void riftkingextras$begin(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, int ticks, int mx, int my, ChatComponent.DisplayMode mode, boolean insertion, CallbackInfo ci) {
        ChatUi.beginChatRender(g);
    }

    @Inject(method = RENDER, at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;popMatrix()Lorg/joml/Matrix3x2fStack;"), require = 0)
    private void riftkingextras$end(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, int ticks, int mx, int my, ChatComponent.DisplayMode mode, boolean insertion, CallbackInfo ci) {
        ChatUi.endChatRender(g);
    }

    /** New messages on top: the newest visible line is drawn (and hit) at the top of the block. */
    @org.spongepowered.asm.mixin.injection.ModifyArg(method = "forEachLine", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent$LineConsumer;accept(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;IF)V"),
            index = 1, require = 0)
    private int riftkingextras$flip(int index) {
        if (!ChatSettings.d.main.newestOnTop) return index;
        ChatComponentAccessor a = (ChatComponentAccessor) (Object) this;
        int n = Math.min(a.rke$trimmed().size() - a.rke$scroll(), ((ChatComponent) (Object) this).getLinesPerPage());
        return Math.max(0, n - 1 - index);
    }

    @Inject(method = "lambda$extractRenderState$1", at = @At("HEAD"), cancellable = true, require = 0)
    private static void riftkingextras$lineBackground(int chatBottom, int entryHeight, ChatComponent.ChatGraphicsAccess graphics, int width, float bgOpacity,
                                                     GuiMessage.Line line, int index, float alpha, CallbackInfo ci) {
        try {
            ChatUi.drawLineBackground(graphics, chatBottom, entryHeight, width, bgOpacity, line, index, alpha);
            ci.cancel();
        } catch (Throwable ignored) {
        }
    }
}
