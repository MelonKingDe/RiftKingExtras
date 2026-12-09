package de.example.riftkingextras.mixin;

import de.example.riftkingextras.CompactDamage;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Damage numbers (invisible armor stands) in short form. */
@Mixin(Entity.class)
public abstract class CompactDamageMixin {
    @Inject(method = "getCustomName", at = @At("RETURN"), cancellable = true, require = 0)
    private void riftkingextras$compact(CallbackInfoReturnable<Component> cir) {
        if (!((Object) this instanceof ArmorStand a) || !a.isInvisible()) return;
        Component c = cir.getReturnValue();
        if (c == null) return;
        Component out = CompactDamage.compact(c);
        if (out != c) cir.setReturnValue(out);
    }
}
