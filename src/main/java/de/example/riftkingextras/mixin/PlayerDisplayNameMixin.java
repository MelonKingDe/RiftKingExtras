package de.example.riftkingextras.mixin;

import de.example.riftkingextras.NametagIcon;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The MelonClient icon as part of the name itself, so it is always exactly where the nametag text is. */
@Mixin(Player.class)
public class PlayerDisplayNameMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$icon(CallbackInfoReturnable<Component> cir) {
        try {
            Component withIcon = NametagIcon.decorate((Player) (Object) this, cir.getReturnValue());
            if (withIcon != null) cir.setReturnValue(withIcon);
        } catch (RuntimeException ignored) {
        }
    }
}
