package de.example.riftkingextras;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;

/**
 * The held item in first person: position, size, rotation, swing speed, no equip animation, and the cosmetic idle
 * animation (after a few seconds without hitting the item is inspected, spun or flipped, like a knife in CS:GO).
 */
public final class Viewmodel {
    private static long lastActiveMs = System.currentTimeMillis();
    private static ItemStack lastItem = ItemStack.EMPTY;

    private Viewmodel() {}

    // ------------------------------------------------------------------ position, size, rotation (+ idle animation)

    /** Called before the held item is drawn in first person. */
    public static void apply(LivingEntity entity, ItemStack stack, PoseStack pose, boolean leftHand) {
        Minecraft mc = Minecraft.getInstance();
        if (entity != mc.player || stack.isEmpty()) return;
        float mirror = leftHand ? -1f : 1f;

        if (ViewmodelConfig.enabled) {
            pose.translate(mirror * ViewmodelConfig.offX / 100f, ViewmodelConfig.offY / 100f, ViewmodelConfig.offZ / 100f);
            if (ViewmodelConfig.rotX != 0) rotate(pose, Axis.XP.rotationDegrees(ViewmodelConfig.rotX / 10f));
            if (ViewmodelConfig.rotY != 0) rotate(pose, Axis.YP.rotationDegrees(mirror * ViewmodelConfig.rotY / 10f));
            if (ViewmodelConfig.rotZ != 0) rotate(pose, Axis.ZP.rotationDegrees(mirror * ViewmodelConfig.rotZ / 10f));
            if (ViewmodelConfig.scaleX != 100 || ViewmodelConfig.scaleY != 100 || ViewmodelConfig.scaleZ != 100) {
                pose.scale(ViewmodelConfig.scaleX / 100f, ViewmodelConfig.scaleY / 100f, ViewmodelConfig.scaleZ / 100f);
            }
        }
        if (ViewmodelConfig.afkEnabled && !leftHand) idleAnimation(pose, mirror);
    }

    /**
     * Called before an empty hand is drawn in first person. The transform is done around the spot where vanilla puts
     * the arm, so a smaller or bigger size keeps the hand in place instead of pulling it to the screen center.
     */
    public static void applyHand(PoseStack pose, boolean leftHand) {
        if (!ViewmodelConfig.enabled || !ViewmodelConfig.applyToHand) return;
        float mirror = leftHand ? -1f : 1f;
        float px = mirror * 0.64f, py = -0.6f, pz = -0.72f;
        pose.translate(mirror * ViewmodelConfig.offX / 100f, ViewmodelConfig.offY / 100f, ViewmodelConfig.offZ / 100f);
        pose.translate(px, py, pz);
        if (ViewmodelConfig.rotX != 0) rotate(pose, Axis.XP.rotationDegrees(ViewmodelConfig.rotX / 10f));
        if (ViewmodelConfig.rotY != 0) rotate(pose, Axis.YP.rotationDegrees(mirror * ViewmodelConfig.rotY / 10f));
        if (ViewmodelConfig.rotZ != 0) rotate(pose, Axis.ZP.rotationDegrees(mirror * ViewmodelConfig.rotZ / 10f));
        if (ViewmodelConfig.scaleX != 100 || ViewmodelConfig.scaleY != 100 || ViewmodelConfig.scaleZ != 100) {
            pose.scale(ViewmodelConfig.scaleX / 100f, ViewmodelConfig.scaleY / 100f, ViewmodelConfig.scaleZ / 100f);
        }
        pose.translate(-px, -py, -pz);
    }

    // ------------------------------------------------------------------ idle animation

    /** Called every client tick: anything you do counts as activity and stops the animation. */
    static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) return;
        ItemStack held = player.getMainHandItem();
        //#if MC >= 26.3
        //$ boolean swinging = player.isSwinging();
        //#else
        boolean swinging = player.swinging;
        //#endif
        boolean active = swinging || player.isUsingItem() || mc.gui.screen() != null
                || mc.options.keyAttack.isDown() || mc.options.keyUse.isDown()
                || held != lastItem && !ItemStack.matches(held, lastItem);
        if (active) lastActiveMs = System.currentTimeMillis();
        lastItem = held;
    }

    private static void rotate(PoseStack pose, org.joml.Quaternionf q) {
        //#if MC >= 26.3
        //$ pose.rotate(q);
        //#else
        pose.mulPose(q);
        //#endif
    }

    private static float smooth(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return t * t * (3f - 2f * t);
    }

    /** Value of a keyframe track: pairs of (time 0..1, value), smoothly blended between the keys. */
    private static float track(float t, float... keys) {
        for (int i = 0; i + 3 < keys.length; i += 2) {
            float t0 = keys[i], v0 = keys[i + 1], t1 = keys[i + 2], v1 = keys[i + 3];
            if (t <= t1) return v0 + (v1 - v0) * smooth((t - t0) / Math.max(0.0001f, t1 - t0));
        }
        return keys[keys.length - 1];
    }

    private static void idleAnimation(PoseStack pose, float mirror) {
        long idle = System.currentTimeMillis() - lastActiveMs - ViewmodelConfig.afkSeconds * 1000L;
        if (idle <= 0) return;
        float speed = ViewmodelConfig.afkSpeed / 100f;
        float seconds = idle / 1000f * speed;

        switch (ViewmodelConfig.afkStyle) {
            case 1 -> { // Spin: a quick twirl around the handle, then a short pause
                float cycle = 2.6f, t = (seconds % cycle) / cycle;
                float angle = track(t, 0f, 0f, 0.55f, 720f, 1f, 720f);
                float lift = track(t, 0f, 0f, 0.15f, 0.08f, 0.45f, 0.08f, 0.6f, 0f, 1f, 0f);
                pose.translate(0f, lift, 0f);
                rotate(pose, Axis.YP.rotationDegrees(mirror * angle));
            }
            case 2 -> { // Flip: tossed up, one turn over, caught again
                float cycle = 2.4f, t = (seconds % cycle) / cycle;
                float up = (float) Math.max(0, Math.sin(Math.min(1f, t / 0.5f) * Math.PI)) * 0.35f;
                float angle = track(t, 0f, 0f, 0.5f, -360f, 1f, -360f);
                pose.translate(0f, up, 0f);
                rotate(pose, Axis.XP.rotationDegrees(angle));
            }
            default -> { // Inspect (like CS:GO): raise and turn to show one side, then the other, then back
                float cycle = 4.2f, t = (seconds % cycle) / cycle;
                float y = track(t, 0f, 0f, 0.15f, 55f, 0.4f, 55f, 0.55f, -55f, 0.8f, -55f, 0.95f, 0f, 1f, 0f);
                float z = track(t, 0f, 0f, 0.15f, -18f, 0.4f, -18f, 0.55f, 14f, 0.8f, 14f, 0.95f, 0f, 1f, 0f);
                float lift = track(t, 0f, 0f, 0.15f, 0.12f, 0.8f, 0.12f, 0.95f, 0f, 1f, 0f);
                float toward = track(t, 0f, 0f, 0.15f, 0.1f, 0.8f, 0.1f, 0.95f, 0f, 1f, 0f);
                pose.translate(mirror * -0.1f * (lift / 0.12f), lift, toward);
                rotate(pose, Axis.YP.rotationDegrees(mirror * y));
                rotate(pose, Axis.ZP.rotationDegrees(mirror * z));
            }
        }
    }

    // ------------------------------------------------------------------ swing speed

    /** The new swing duration (ticks) of the local player; other entities keep theirs. */
    public static int swingDuration(LivingEntity entity, int original) {
        if (!ViewmodelConfig.enabled || entity != Minecraft.getInstance().player) return original;
        int base = original;
        if (ViewmodelConfig.noHaste) {
            //#if MC >= 26.3
            //$ var swing = entity.getCurrentSwing();
            //$ InteractionHand hand = swing != null ? swing.hand() : InteractionHand.MAIN_HAND;
            //$ base = entity.getItemInHand(hand).getOrDefault(net.minecraft.core.component.DataComponents.SWING_ANIMATION,
            //$         net.minecraft.world.item.component.SwingAnimation.DEFAULT).duration();
            //#else
            InteractionHand hand = entity.swingingArm != null ? entity.swingingArm : InteractionHand.MAIN_HAND;
            base = entity.getItemInHand(hand).getSwingAnimation().duration();
            //#endif
        }
        if (ViewmodelConfig.swingSpeed == 100 && !ViewmodelConfig.noHaste) return original;
        return Math.max(2, Math.round(base * 100f / ViewmodelConfig.swingSpeed));
    }

    // ------------------------------------------------------------------ no equip animation

    private static Field[] heightFields = null;
    private static Field mainItemField = null, offItemField = null;
    private static boolean equipBroken = false;

    /** After the held item renderer ticked: show the current item at once, without lowering and raising it. */
    public static void afterRendererTick(Object renderer) {
        if (!ViewmodelConfig.enabled || !ViewmodelConfig.noEquip || equipBroken) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        try {
            if (heightFields == null) {
                Class<?> c = renderer.getClass();
                heightFields = new Field[]{field(c, "mainHandHeight"), field(c, "oMainHandHeight"),
                        field(c, "offHandHeight"), field(c, "oOffHandHeight")};
                mainItemField = field(c, "mainHandItem");
                offItemField = field(c, "offHandItem");
            }
            mainItemField.set(renderer, player.getMainHandItem());
            offItemField.set(renderer, player.getOffhandItem());
            for (Field f : heightFields) f.setFloat(renderer, 1.0f);
        } catch (ReflectiveOperationException | RuntimeException e) {
            equipBroken = true; // the fields have other names in this version: the option does nothing
        }
    }

    private static Field field(Class<?> c, String name) throws NoSuchFieldException {
        Field f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }
}
