package de.example.riftkingextras.blendframes;

import net.fabricmc.api.ClientModInitializer;
//#if MC < 26.4
//$ import net.minecraft.client.renderer.pipeline.RenderPipelines;
//#endif

public class BlendFrames implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		//#if MC >= 26.4
		// 26.4 renders with render pass layouts; Blend Frames is not ported there yet
		if (true) return;
		//#endif
		BlendConfig.load();
		BlendKeys.register();
		// Registering lets the pipeline be precompiled alongside the vanilla ones on resource load.
		//#if MC < 26.4
		//$ RenderPipelines.register(FrameBlender.PIPELINE);
		//#endif
	}
}
