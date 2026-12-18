package de.example.riftkingextras.mixin;

import de.example.riftkingextras.chat.ChatSettings;
import de.example.riftkingextras.chat.ChatUi;
import net.minecraft.client.Minecraft;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Chat text right-aligned and without shadow (window look), in drawing, hovering and clicking alike. */
@Mixin(targets = {
        "net.minecraft.client.gui.components.ChatComponent$DrawingBackgroundGraphicsAccess",
        "net.minecraft.client.gui.components.ChatComponent$DrawingFocusedGraphicsAccess",
        "net.minecraft.client.gui.components.ChatComponent$ClickableTextOnlyGraphicsAccess"})
public abstract class ChatTextAccessMixin {
    @ModifyArgs(method = "handleMessage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/ActiveTextCollector;accept(Lnet/minecraft/client/gui/TextAlignment;IILnet/minecraft/client/gui/ActiveTextCollector$Parameters;Lnet/minecraft/util/FormattedCharSequence;)V"),
            require = 0)
    private void riftkingextras$text(Args args) {
        FormattedCharSequence seq = args.get(4);
        if (ChatSettings.d.main.alignRight && seq != null) {
            int x = args.get(1);
            args.set(1, x + ChatUi.localWidth() - Minecraft.getInstance().font.width(seq));
        }
        args.set(4, ChatUi.shadowless(seq));
    }
}
