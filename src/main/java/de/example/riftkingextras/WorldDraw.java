package de.example.riftkingextras;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Boxes and beams in the world (waypoints). Features add their shapes each frame through {@link #register}; they are
 * drawn as coloured quads, optionally through walls.
 */
public final class WorldDraw {
    private WorldDraw() {}

    private static final Identifier WHITE = Identifier.fromNamespaceAndPath(RiftKingExtrasClient.MOD_ID, "textures/misc/white.png");
    private static final int LIGHT = 0xF000F0;
    private static final List<Consumer<WorldDraw.Frame>> SOURCES = new ArrayList<>();

    /** One frame of shapes; coordinates are world coordinates. */
    public static final class Frame {
        final PoseStack pose;
        final SubmitNodeCollector out;
        final Vec3 cam;
        final float yaw;

        Frame(PoseStack pose, SubmitNodeCollector out, Vec3 cam, float yaw) {
            this.pose = pose;
            this.out = out;
            this.cam = cam;
            this.yaw = yaw;
        }

        /**
         * A flat rectangle that faces the camera, centred on (x, y, z); from/to are 0..1 along its width (for bars),
         * w and h in blocks.
         */
        public void billboard(double x, double y, double z, double w, double h, double from, double to, int argb, boolean throughWalls) {
            double rad = Math.toRadians(yaw);
            float rx = (float) -Math.cos(rad), rz = (float) -Math.sin(rad);
            float cx = (float) (x - cam.x), cy = (float) (y - cam.y), cz = (float) (z - cam.z);
            float a = (float) ((from - 0.5) * w), b = (float) ((to - 0.5) * w);
            float y0 = cy - (float) h / 2, y1 = cy + (float) h / 2;
            RenderType type = throughWalls ? RenderTypes.textSeeThrough(WHITE) : RenderTypes.text(WHITE);
            out.submitCustomGeometry(pose, type, (p, v) -> quad(v, p,
                    cx + rx * a, y0, cz + rz * a, cx + rx * b, y0, cz + rz * b,
                    cx + rx * b, y1, cz + rz * b, cx + rx * a, y1, cz + rz * a, argb));
        }

        public Vec3 camera() {
            return cam;
        }

        /** A filled box from (x0,y0,z0) to (x1,y1,z1). */
        public void box(double x0, double y0, double z0, double x1, double y1, double z1, int argb, boolean throughWalls) {
            float a0 = (float) (x0 - cam.x), b0 = (float) (y0 - cam.y), c0 = (float) (z0 - cam.z);
            float a1 = (float) (x1 - cam.x), b1 = (float) (y1 - cam.y), c1 = (float) (z1 - cam.z);
            RenderType type = throughWalls ? RenderTypes.textSeeThrough(WHITE) : RenderTypes.text(WHITE);
            out.submitCustomGeometry(pose, type, (p, v) -> {
                quad(v, p, a0, b0, c0, a1, b0, c0, a1, b1, c0, a0, b1, c0, argb); // north
                quad(v, p, a0, b0, c1, a0, b1, c1, a1, b1, c1, a1, b0, c1, argb); // south
                quad(v, p, a0, b0, c0, a0, b1, c0, a0, b1, c1, a0, b0, c1, argb); // west
                quad(v, p, a1, b0, c0, a1, b0, c1, a1, b1, c1, a1, b1, c0, argb); // east
                quad(v, p, a0, b1, c0, a1, b1, c0, a1, b1, c1, a0, b1, c1, argb); // top
                quad(v, p, a0, b0, c0, a0, b0, c1, a1, b0, c1, a1, b0, c0, argb); // bottom
            });
        }

        /** A block-sized box at a block position. */
        public void block(int x, int y, int z, int argb, boolean throughWalls) {
            box(x - 0.002, y - 0.002, z - 0.002, x + 1.002, y + 1.002, z + 1.002, argb, throughWalls);
        }

        /** A thin beam of light up from a block (like a beacon). */
        public void beam(int x, int y, int z, int argb) {
            box(x + 0.35, y + 1, z + 0.35, x + 0.65, y + 120, z + 0.65, (argb & 0xFFFFFF) | 0x50000000, false);
        }
    }

    private static void quad(VertexConsumer v, PoseStack.Pose p, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3, int c) {
        v.addVertex(p, x0, y0, z0).setColor(c).setUv(0f, 0f).setLight(LIGHT);
        v.addVertex(p, x1, y1, z1).setColor(c).setUv(0f, 1f).setLight(LIGHT);
        v.addVertex(p, x2, y2, z2).setColor(c).setUv(1f, 1f).setLight(LIGHT);
        v.addVertex(p, x3, y3, z3).setColor(c).setUv(1f, 0f).setLight(LIGHT);
        // the other side too, in case back faces are culled
        v.addVertex(p, x3, y3, z3).setColor(c).setUv(1f, 0f).setLight(LIGHT);
        v.addVertex(p, x2, y2, z2).setColor(c).setUv(1f, 1f).setLight(LIGHT);
        v.addVertex(p, x1, y1, z1).setColor(c).setUv(0f, 1f).setLight(LIGHT);
        v.addVertex(p, x0, y0, z0).setColor(c).setUv(0f, 0f).setLight(LIGHT);
    }

    public static void register(Consumer<Frame> source) {
        SOURCES.add(source);
    }

    static void init() {
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            if (SOURCES.isEmpty()) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Vec3 cam;
            float yaw;
            try {
                cam = context.levelState().cameraRenderState.pos;
                yaw = context.levelState().cameraRenderState.yRot;
            } catch (Throwable t) {
                return;
            }
            Frame f = new Frame(new PoseStack(), context.submitNodeCollector(), cam, yaw);
            for (Consumer<Frame> s : SOURCES) {
                try {
                    s.accept(f);
                } catch (Throwable t) {
                    // one broken source must not stop the others
                }
            }
        });
    }
}
