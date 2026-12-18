package de.example.riftkingextras.blendframes.compat;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.jspecify.annotations.Nullable;

/**
 * The few render calls that differ between Minecraft versions (26.2: com.mojang.blaze3d, 26.3+: com.mojang.renderpearl;
 * the class moves are done by versions/<mc>.remap).
 */
public final class Gfx {
	private Gfx() {}

	public static BindGroupLayout.Builder samplers(BindGroupLayout.Builder builder, String... names) {
		//#if MC >= 26.3
		//$ for (String name : names) builder = builder.withUniform(name, com.mojang.renderpearl.api.pipeline.UniformType.COMBINED_IMAGE_SAMPLER);
		//#else
		for (String name : names) builder = builder.withSampler(name);
		//#endif
		return builder;
	}

	/** Non-null when the pipeline's shader compiled; the device caches compiled pipelines. */
	public static @Nullable Object compile(RenderPipeline pipeline) {
		//#if MC >= 26.4
		//$ CompiledRenderPipeline compiled = RenderSystem.getCompiledPipelineNullable(pipeline,
		//$         net.minecraft.client.renderer.RenderPassLayouts.COLOR_ONLY.subpass(0));
		//$ return compiled != null && !compiled.isClosed() ? compiled : null;
		//#elif MC >= 26.3
		//$ CompiledRenderPipeline compiled = RenderSystem.getCompiledPipelineNullable(pipeline);
		//$ return compiled != null && !compiled.isClosed() ? compiled : null;
		//#else
		CompiledRenderPipeline compiled = RenderSystem.getDevice().precompilePipeline(pipeline);
		return compiled != null && compiled.isValid() ? compiled : null;
		//#endif
	}

	public static void setPipeline(RenderPass pass, RenderPipeline pipeline, Object compiled) {
		//#if MC >= 26.4
		//$ pass.setPipeline(compiled instanceof CompiledRenderPipeline c ? c : RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
		//#elif MC >= 26.3
		//$ pass.setPipeline(compiled instanceof CompiledRenderPipeline c ? c : RenderSystem.getCompiledPipeline(pipeline));
		//#else
		pass.setPipeline(pipeline);
		//#endif
	}

	public static void bindSampler(RenderPass pass, String name, GpuTextureView view, GpuSampler sampler) {
		//#if MC >= 26.3
		//$ pass.setUniform(name, view, sampler);
		//#else
		pass.bindTexture(name, view, sampler);
		//#endif
	}

	public static TextureTarget colorTarget(String name, int width, int height) {
		//#if MC >= 26.3
		//$ return new TextureTarget(name, width, height, GpuFormat.RGBA8_UNORM, null);
		//#else
		return new TextureTarget(name, width, height, false, GpuFormat.RGBA8_UNORM);
		//#endif
	}

	public static TextureTarget colorDepthTarget(String name, int width, int height) {
		//#if MC >= 26.3
		//$ return new TextureTarget(name, width, height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
		//#else
		return new TextureTarget(name, width, height, true, GpuFormat.RGBA8_UNORM);
		//#endif
	}
}
