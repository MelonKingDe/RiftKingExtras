package de.example.riftkingextras.blendframes;

import net.fabricmc.api.ClientModInitializer;
//#if MC < 26.4
import net.minecraft.client.renderer.RenderPipelines;
//#endif

public class BlendFrames implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlendConfig.load();
		BlendKeys.register();
		// Registering lets the pipeline be precompiled alongside the vanilla ones on resource load.
		//#if MC >= 26.4
		//$ try {
		//$     net.minecraft.client.renderer.pipeline.RenderPipelines.precompiled(FrameBlender.PIPELINE,
		//$             net.minecraft.client.renderer.RenderPassLayouts.COLOR_ONLY);
		//$ } catch (RuntimeException e) {
		//$     // too late for the start-up list: it is compiled when first used
		//$ }
		//#else
		RenderPipelines.register(FrameBlender.PIPELINE);
		//#endif
	}
}
