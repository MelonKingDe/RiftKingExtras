package de.example.riftkingextras.mixin;

import de.example.riftkingextras.chat.ChatSettings;
import de.example.riftkingextras.chat.ChatUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tabs, search, selection, click to copy and the message menu in the chat screen. */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin extends Screen {
    @Shadow
    protected EditBox input;

    protected ChatScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private void riftkingextras$init(CallbackInfo ci) {
        EditBox box = ChatUi.createSearchBox(this.font, text -> {
            if (this.input != null) {
                this.input.setValue(text);
                this.setFocused(this.input);
            }
        });
        this.addRenderableWidget(box);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void riftkingextras$render(GuiGraphicsExtractor g, CallbackInfo ci) { int mx = g.mouseX(); int my = g.mouseY(); float partial = g.partialTicks();
        try {
            ChatUi.renderScreen((ChatScreen) (Object) this, g, mx, my);
        } catch (Throwable ignored) {
        }
    }

    @ModifyArg(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 0), index = 4, require = 0)
    private int riftkingextras$inputBackground(int color) {
        return ChatSettings.d.main.rkeStyle ? 0xE00E0E14 : color;
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        try {
            if (ChatUi.mouseClicked((ChatScreen) (Object) this, event.x(), event.y(), event.button(), event.modifiers())) cir.setReturnValue(true);
        } catch (Throwable ignored) {
        }
    }

    @ModifyArg(method = "mouseClicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/ActiveTextCollector$ClickableStyleFinder;<init>(Lnet/minecraft/client/gui/Font;II)V"), index = 1, require = 0)
    private int riftkingextras$clickX(int x) {
        return x - ChatSettings.d.offsetX;
    }

    @ModifyArg(method = "mouseClicked", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/ActiveTextCollector$ClickableStyleFinder;<init>(Lnet/minecraft/client/gui/Font;II)V"), index = 2, require = 0)
    private int riftkingextras$clickY(int y) {
        return y - ChatSettings.d.offsetY - Math.round(de.example.riftkingextras.chat.ChatUi.drop());
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true, require = 0)
    private void riftkingextras$key(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        try {
            if (ChatUi.keyPressed((ChatScreen) (Object) this, event.key(), event.modifiers())) cir.setReturnValue(true);
        } catch (Throwable ignored) {
        }
    }

    /** Typed in a tab like Party or Guild: sent with its command (/pc, /gc, /r, /fc ...). */
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "handleChatInput", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private String riftkingextras$route(String message) {
        try {
            return de.example.riftkingextras.chat.ChatCore.routeMessage(message);
        } catch (Throwable t) {
            return message;
        }
    }

    @Inject(method = "removed", at = @At("TAIL"), require = 0)
    private void riftkingextras$removed(CallbackInfo ci) {
        ChatUi.onScreenClosed();
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        try {
            if (ChatUi.mouseDragged(event.x(), event.y())) return true;
        } catch (Throwable ignored) {
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        try {
            if (ChatUi.mouseReleased(event.x(), event.y())) return true;
        } catch (Throwable ignored) {
        }
        return super.mouseReleased(event);
    }
}
