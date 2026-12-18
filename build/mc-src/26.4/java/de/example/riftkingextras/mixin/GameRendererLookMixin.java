package de.example.riftkingextras.mixin;

import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import de.example.riftkingextras.RkeLook;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** RKE Look screen filter: applied after the world is drawn and before the HUD. */
@Mixin(GameRenderer.class)
public abstract class GameRendererLookMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private CrossFrameResourcePool resourcePool;
    @Shadow @Final private com.mojang.blaze3d.pipeline.RenderTarget mainRenderTarget;

    //#if MC >= 26.3
    @Inject(method = "render()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"), require = 0)
    private void riftkingextras$look(CallbackInfo ci) {
    //#else
    //$ @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V",
            //$ at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"), require = 0)
    //$ private void riftkingextras$look(DeltaTracker delta, boolean renderLevel, CallbackInfo ci) {
    //#endif
        RkeLook.apply(this.minecraft, this.mainRenderTarget, this.resourcePool);
    }
}
