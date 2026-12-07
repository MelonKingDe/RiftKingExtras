package de.example.riftkingextras.mixin;

import de.example.riftkingextras.MiscConfig;
import de.example.riftkingextras.RkeVisuals;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Mobs flash violet instead of red when hit (read once at game start). */
@Mixin(OverlayTexture.class)
public abstract class OverlayTextureMixin {
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = -1291911168), require = 0)
    private int riftkingextras$hitColor(int original) {
        return MiscConfig.lookHitColor ? RkeVisuals.HIT_COLOR : original;
    }
}
