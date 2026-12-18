package de.example.riftkingextras;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
//#if MC < 26.4
import net.minecraft.client.renderer.texture.AbstractTexture;
//#endif
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.Optional;
import java.util.OptionalDouble;

/**
 * The animated rift skybox. It is drawn right after the vanilla sky color (before sun, moon and stars), the same way
 * the game draws the End sky: a textured mesh around the camera in the END_SKY pipeline. Several layers turn at
 * different speeds and pulse, so the sky slowly swirls:
 * <ul>
 *   <li>nebula: the dark purple base, covers the vanilla sky</li>
 *   <li>two swirl layers: soft purple clouds, tilted and turning against each other</li>
 *   <li>rifts: glowing cracks that pulse and flicker</li>
 *   <li>stars: two passes with a different phase, so they twinkle</li>
 * </ul>
 */
public final class RiftSky {
    private static final Identifier NEBULA = tex("rift_nebula");
    private static final Identifier SWIRL = tex("rift_swirl");
    private static final Identifier CRACKS = tex("rift_cracks");
    private static final Identifier STARS = tex("rift_stars");
    private static final Identifier SHOOTING = tex("rift_shooting_star");

    private static final int SEG_LON = 64, SEG_LAT = 32;
    private static final float RADIUS = 100f;

    private static GpuBuffer sphere;
    private static int indexCount;
    private static boolean broken = false;
    private static final long START = System.nanoTime();
    private static volatile long lastDrawMs = 0;
    private static volatile float dayFactor = 1f;
    /** True in a dimension without the normal sky, where the mod switched the sky on (the Rift, the End ...). */
    public static volatile boolean forced = false;

    private RiftSky() {}

    private static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath("riftkingextras", "textures/environment/" + name + ".png");
    }

    /** True while the rift sky is being drawn (used for the fog color). */
    public static boolean active() {
        return MiscConfig.riftSky && !broken && System.currentTimeMillis() - lastDrawMs < 500;
    }

    public static boolean hideSunMoonStars() {
        return MiscConfig.riftSky && !broken && MiscConfig.riftSkyHideSun;
    }

    public static boolean hideSunrise() {
        return MiscConfig.riftSky && !broken;
    }

    /** 0.35 (night) .. 1 (day), from the vanilla sky color. */
    public static float dayFactor() {
        return dayFactor;
    }

    /** From 26.3 on the sky disc is drawn into a render pass that is still open: the rift sky goes into it too. */
    private static RenderPass sharedPass;

    public static void render(RenderTarget target, int skyColor, RenderPass pass) {
        sharedPass = pass;
        try {
            render(target, skyColor);
        } finally {
            sharedPass = null;
        }
    }

    /** Called after the vanilla sky disc was drawn; skyColor is its ARGB color. */
    public static void render(RenderTarget target, int skyColor) {
        if (!MiscConfig.riftSky || broken || target == null && sharedPass == null) return;
        try {
            if (sphere == null) buildSphere();
            lastDrawMs = System.currentTimeMillis();

            float day = 1f;
            if (MiscConfig.riftSkyFollowDay) {
                int r = skyColor >> 16 & 0xFF, g = skyColor >> 8 & 0xFF, b = skyColor & 0xFF;
                float lum = Math.max(r, Math.max(g, b)) / 255f;
                day = Math.max(0.35f, Math.min(1f, 0.3f + lum * 1.0f));
            }
            dayFactor = day;
            float bright = day * MiscConfig.riftSkyBrightness / 100f;
            float t = (System.nanoTime() - START) / 1_000_000_000f * MiscConfig.riftSkySpeed / 100f;
            float glow = MiscConfig.riftSkyCracks / 100f;

            // nebula: the base, turns very slowly
            float spin = t * 0.5f;
            float breathe = 0.92f + 0.08f * (float) Math.sin(t * 0.35f);
            draw(target, NEBULA, rot(spin, 0f, 0f), bright * breathe, bright * breathe, bright * breathe, 1f);

            // swirl layers: tilted, turning against each other
            float sw = 0.45f + 0.15f * (float) Math.sin(t * 0.27f);
            draw(target, SWIRL, rot(-t * 1.4f, 16f, 8f), bright, bright * 0.9f, bright, sw);
            draw(target, SWIRL, rot(t * 2.1f + 140f, -22f, -5f), bright * 0.9f, bright * 0.8f, bright, sw * 0.6f);

            // rifts: pulse and a little flicker
            if (glow > 0.01f) {
                float pulse = 0.6f + 0.4f * (float) Math.sin(t * 1.1f);
                float flicker = 0.9f + 0.1f * (float) Math.sin(t * 7.3f) * (float) Math.sin(t * 3.1f);
                float a = Math.min(1f, glow * pulse * flicker);
                float cb = Math.min(1.6f, (0.7f + 0.3f * day) * MiscConfig.riftSkyBrightness / 100f * (0.9f + 0.3f * pulse));
                draw(target, CRACKS, rot(spin, 0f, 0f), cb, cb, cb, a);
            }

            // stars: two passes out of phase, so they twinkle
            float s1 = 0.55f + 0.45f * (float) Math.sin(t * 1.7f);
            float s2 = 0.55f + 0.45f * (float) Math.sin(t * 1.7f + 3.14f);
            float sb = Math.min(1.5f, (0.75f + 0.25f * (1f - day)) * MiscConfig.riftSkyBrightness / 100f);
            draw(target, STARS, rot(spin, 0f, 0f), sb, sb, sb, s1);
            draw(target, STARS, rot(spin + 97f, 180f, 0f), sb, sb, sb, s2 * 0.8f);

            // now and then a shooting star
            if (MiscConfig.shootingStars) shootingStar(target, sb);
        } catch (Throwable e) {
            broken = true;
            System.err.println("[RKE] rift sky disabled: " + e);
        }
    }

    // ------------------------------------------------------------------ shooting stars

    private static final java.util.Random RANDOM = new java.util.Random();
    private static long nextStar = System.currentTimeMillis() + 8_000;
    private static long starStart = 0;
    private static float starYaw, starTiltX, starTiltZ;
    private static final long STAR_MS = 900;

    /**
     * The texture holds one streak lying along a circle of latitude; turning the sphere around its axis moves the
     * streak along itself (head first), the random tilts give every star its own direction.
     */
    private static void shootingStar(RenderTarget target, float bright) {
        long now = System.currentTimeMillis();
        if (starStart == 0 && now >= nextStar) {
            starStart = now;
            starYaw = RANDOM.nextFloat() * 360f;
            starTiltX = (RANDOM.nextFloat() - 0.5f) * 70f;
            starTiltZ = (RANDOM.nextFloat() - 0.5f) * 50f;
        }
        if (starStart == 0) return;
        float k = (now - starStart) / (float) STAR_MS;
        if (k >= 1f) {
            starStart = 0;
            nextStar = now + 20_000 + RANDOM.nextInt(40_000);
            return;
        }
        float alpha = Math.min(1f, k / 0.12f) * Math.min(1f, (1f - k) / 0.35f);
        float b = Math.min(1.6f, bright * 1.2f);
        draw(target, SHOOTING, rot(starYaw + k * 28f, starTiltX, starTiltZ), b, b, b, alpha);
    }

    private static Matrix4f rot(float yawDeg, float tiltXDeg, float tiltZDeg) {
        Matrix4f m = RenderSystem.getModelViewMatrixCopy();
        if (tiltXDeg != 0f) m.rotateX((float) Math.toRadians(tiltXDeg));
        if (tiltZDeg != 0f) m.rotateZ((float) Math.toRadians(tiltZDeg));
        m.rotateY((float) Math.toRadians(yawDeg));
        return m;
    }

    //#if MC >= 26.4
    //$ // 26.4: drawn into the open sky pass with the vanilla end-sky pipeline (textured, tinted sphere)
    //$ private static void draw(RenderTarget target, Identifier texId, Matrix4f modelView, float r, float g, float b, float a) {
    //$     if (a <= 0.005f || sharedPass == null) return;
    //$     net.minecraft.client.renderer.texture.TextureHandle texture = Minecraft.getInstance().getTextureManager().getTexture(texId);
    //$     RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
    //$     GpuBuffer indexBuffer = indices.getBuffer(indexCount);
    //$     GpuBufferSlice transform = RenderSystem.getDynamicUniforms().writeTransform(modelView, new Vector4f(r, g, b, a));
    //$     RenderPass pass = sharedPass;
    //$     com.mojang.blaze3d.pipeline.RenderPipeline pipeline = net.minecraft.client.renderer.pipeline.RenderPipelines.sky(
    //$             new net.minecraft.client.renderer.pipeline.RenderPipelines.SkyParameters(net.minecraft.client.renderer.SkyRenderer.SkyElement.END_SKY));
    //$     pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
    //$     RenderSystem.bindDefaultUniforms(pass);
    //$     for (var layout : pipeline.getBindGroupLayouts()) {
    //$         for (var u : layout.uniforms()) {
    //$             if (u.type() == com.mojang.renderpearl.api.pipeline.UniformType.COMBINED_IMAGE_SAMPLER) {
    //$                 pass.setUniform(u.name(), texture.textureView(), texture.sampler());
    //$             } else if (u.name().contains("Transform")) {
    //$                 pass.setUniform(u.name(), transform);
    //$             }
    //$         }
    //$     }
    //$     pass.setVertexBuffer(0, sphere.slice());
    //$     pass.setIndexBuffer(indexBuffer, indices.type());
    //$     pass.drawIndexed(indexCount, 1, 0, 0, 0);
    //$ }
    //$
    //#else
    private static void draw(RenderTarget target, Identifier texId, Matrix4f modelView, float r, float g, float b, float a) {
        if (a <= 0.005f) return;
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(texId);
        RenderSystem.AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
        GpuBuffer indexBuffer = indices.getBuffer(indexCount);
        GpuBufferSlice transform = RenderSystem.getDynamicUniforms().writeTransform(modelView, new Vector4f(r, g, b, a));
        if (sharedPass != null) {
            drawInto(sharedPass, texture, transform, indexBuffer, indices);
            return;
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "RiftKingExtras rift sky",
                target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
            drawInto(pass, texture, transform, indexBuffer, indices);
        }
    }

    private static void drawInto(RenderPass pass, AbstractTexture texture, GpuBufferSlice transform, GpuBuffer indexBuffer,
                                 RenderSystem.AutoStorageIndexBuffer indices) {
        //#if MC >= 26.3
        //$ pass.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.END_SKY));
        //#else
        pass.setPipeline(RenderPipelines.END_SKY);
        //#endif
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms", transform);
        //#if MC >= 26.3
        //$ pass.setUniform("Sampler0", texture.getTextureView(), texture.getSampler());
        //#else
        pass.bindTexture("Sampler0", texture.getTextureView(), texture.getSampler());
        //#endif
        pass.setVertexBuffer(0, sphere.slice());
        pass.setIndexBuffer(indexBuffer, indices.type());
        pass.drawIndexed(indexCount, 1, 0, 0, 0);
    }
    //#endif

    /** A sphere around the camera with equirectangular texture coordinates; every quad twice (both sides). */
    private static void buildSphere() {
        int quads = SEG_LON * SEG_LAT * 2;
        int vertexSize = DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize();
        try (ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(quads * 4 * vertexSize)) {
            BufferBuilder buf = new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int j = 0; j < SEG_LAT; j++) {
                float v0 = (float) j / SEG_LAT, v1 = (float) (j + 1) / SEG_LAT;
                for (int i = 0; i < SEG_LON; i++) {
                    float u0 = (float) i / SEG_LON, u1 = (float) (i + 1) / SEG_LON;
                    float[] a = point(u0, v0), b = point(u1, v0), c = point(u1, v1), d = point(u0, v1);
                    quad(buf, a, u0, v0, b, u1, v0, c, u1, v1, d, u0, v1);
                    quad(buf, d, u0, v1, c, u1, v1, b, u1, v0, a, u0, v0);
                }
            }
            try (MeshData mesh = buf.buildOrThrow()) {
                sphere = RenderSystem.getDevice().createBuffer(() -> "RiftKingExtras rift sky", 40, mesh.vertexBuffer());
            }
        }
        indexCount = quads * 6;
    }

    private static float[] point(float u, float v) {
        double lon = u * Math.PI * 2, lat = (0.5 - v) * Math.PI;
        return new float[]{(float) (Math.cos(lat) * Math.cos(lon)) * RADIUS, (float) Math.sin(lat) * RADIUS,
                (float) (Math.cos(lat) * Math.sin(lon)) * RADIUS};
    }

    private static void quad(BufferBuilder buf, float[] p1, float u1, float v1, float[] p2, float u2, float v2,
                             float[] p3, float u3, float v3, float[] p4, float u4, float v4) {
        buf.addVertex(p1[0], p1[1], p1[2]).setUv(u1, v1).setColor(0xFFFFFFFF);
        buf.addVertex(p2[0], p2[1], p2[2]).setUv(u2, v2).setColor(0xFFFFFFFF);
        buf.addVertex(p3[0], p3[1], p3[2]).setUv(u3, v3).setColor(0xFFFFFFFF);
        buf.addVertex(p4[0], p4[1], p4[2]).setUv(u4, v4).setColor(0xFFFFFFFF);
    }

    /** The distance fog in the colors of the sky (dark purple), not under water or in lava. */
    public static void tintFog(Vector4f fog) {
        if (!MiscConfig.riftSkyFog || !active()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && (mc.player.isUnderWater() || mc.player.isInLava())) return;
        float k = dayFactor * MiscConfig.riftSkyBrightness / 100f;
        float r = 0.13f * k, g = 0.07f * k, b = 0.22f * k;
        float mix = 0.85f;
        fog.set(fog.x + (r - fog.x) * mix, fog.y + (g - fog.y) * mix, fog.z + (b - fog.z) * mix, fog.w);
    }
}
