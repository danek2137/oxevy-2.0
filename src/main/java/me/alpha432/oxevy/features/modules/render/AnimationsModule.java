package me.alpha432.oxevy.features.modules.render;

import me.alpha432.oxevy.event.impl.network.PacketEvent;
import me.alpha432.oxevy.event.system.Subscribe;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.PoseStack;
//? if < 26.3 {
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
//?}

//? if >= 26.3 {
/*
public class AnimationsModule extends Module {
    public final Setting<Boolean> mainHand = bool("Main Hand", true);
    public final Setting<Boolean> offHand = bool("Off Hand", true);

    public AnimationsModule() {
        super("Animations", "Changes the speed and look of hand animations (mining/attacking)", Category.RENDER);
    }

    public boolean shouldApply() {
        return false;
    }

    public boolean isThunderHackMode() {
        return false;
    }
}
*///?} else {
public class AnimationsModule extends Module {

    public enum Mode {
        Vanilla,
        Old,
        Smooth,
        Big,
        Slide,
        Classic,
        UpDown,
        Side,
        BackForward,
        Flick,
        SpinBack,
        Scale,
        SpinForward,
        Hook,
        HookForward,
        HookVertical,
        Stab,
        Twist,
        WiredStab
    }

    public final Setting<Mode> mode = mode("Mode", Mode.Vanilla);
    public final Setting<Double> speed = num("Speed", 1.0, 0.5, 4.0);
    public final Setting<Double> arc = num("Arc", 1.0, 0.25, 2.5);
    public final Setting<Boolean> mainHandOnly = bool("Main Hand Only", true);
    public final Setting<Boolean> mainHand = bool("Main Hand", true);
    public final Setting<Boolean> offHand = bool("Off Hand", true);
    private volatile boolean flip;

    public AnimationsModule() {
        super("Animations", "Changes the speed and look of hand animations (mining/attacking)", Category.RENDER);
    }

    public boolean shouldApply() {
        if (!isEnabled()) return false;
        if (speed.getValue() != 1.0) return true;
        return mode.getValue() != Mode.Vanilla;
    }

    public boolean isThunderHackMode() {
        return switch (mode.getValue()) {
            case Classic, UpDown, Side, BackForward, Flick, SpinBack, Scale, SpinForward,
                 Hook, HookForward, HookVertical, Stab, Twist, WiredStab -> true;
            default -> false;
        };
    }

    @Subscribe
    public void onSwingPacket(PacketEvent.Send event) {
        if (event.getPacket() instanceof ServerboundSwingPacket) {
            flip = !flip;
        }
    }

    public boolean applyThunderHackSwing(PoseStack matrices, HumanoidArm arm, float progress,
                                         float equipProgress, HandViewModule handView) {
        float dir = arm == HumanoidArm.RIGHT ? 1.0f : -1.0f;
        float g = Mth.sin(Mth.sqrt(progress) * (float) Math.PI);
        Mode currentMode = mode.getValue();
        if (arm == HumanoidArm.LEFT && usesLeftArmVanillaSwing(currentMode)) {
            translateToViewModel(matrices, handView, true);
            applyVanillaSwingRotation(matrices, arm, progress);
            translateBackFromViewModel(matrices, handView, true);
            return true;
        }
        if (currentMode == Mode.WiredStab && progress <= 0.0f) {
            return false;
        }
        switch (currentMode) {
            case Classic -> {
                applyEquipYDelta(matrices, -0.4f * g, equipProgress);
                translateToViewModel(matrices, handView, false);
                float f = Mth.sin(progress * progress * (float) Math.PI);
                matrices.mulPose(Axis.YP.rotationDegrees(dir * (45.0f + f * -20.0f)));
                matrices.mulPose(Axis.ZP.rotationDegrees(dir * g * -20.0f));
                matrices.mulPose(Axis.XP.rotationDegrees(g * 0.0f));
                matrices.mulPose(Axis.YP.rotationDegrees(dir * -45.0f));
                translateBackFromViewModel(matrices, handView, false);
            }
            case UpDown -> {
                float bob = 0.2f * Mth.sin(Mth.sqrt(progress) * ((float) Math.PI * 2));
                applyEquipYDelta(matrices, bob, equipProgress);
            }
            case Side -> {
                applyEquipYDelta(matrices, -0.4f * g, equipProgress);
                translateToViewModel(matrices, handView, false);
                matrices.mulPose(Axis.YP.rotationDegrees(dir * 45.0f));
                matrices.mulPose(Axis.ZP.rotationDegrees(dir * g * -70.0f));
                matrices.mulPose(Axis.XP.rotationDegrees(-70.0f));
                matrices.mulPose(Axis.YP.rotationDegrees(dir * -45.0f));
                translateBackFromViewModel(matrices, handView, false);
            }
            case BackForward -> {
                applyEquipYDelta(matrices, 0.0f, equipProgress);
                translateToViewModel(matrices, handView, false);
                float backForward = progress > 0.0f ? -Mth.sin(progress * 13.0f) * 37.0f : 0.0f;
                matrices.mulPose(Axis.XP.rotationDegrees(backForward));
                translateBackFromViewModel(matrices, handView, false);
            }
            case Flick -> {
                applyEquipYDelta(matrices, 0.0f, equipProgress);
                translateToViewModel(matrices, handView, false);
                matrices.mulPose(Axis.ZP.rotationDegrees(dir * g * -20.0f));
                translateBackFromViewModel(matrices, handView, false);
            }
            case SpinBack -> {
                translateToViewModel(matrices, handView, false);
                matrices.mulPose(Axis.XP.rotationDegrees(progress * (flip ? 360.0f : -360.0f)));
                translateBackFromViewModel(matrices, handView, false);
            }
            case Scale -> {
                float scale = -Mth.sin(progress * 3.0f) / 2.0f + 1.0f;
                matrices.scale(scale, scale, scale);
            }
            case SpinForward -> {
                translateToViewModel(matrices, handView, false);
                matrices.mulPose(Axis.XP.rotationDegrees(progress * -360.0f));
                translateBackFromViewModel(matrices, handView, false);
            }
            case Hook -> {
                applyEquipYDelta(matrices, 0.0f, equipProgress);
                translateToViewModel(matrices, handView, false);
                matrices.mulPose(Axis.XP.rotationDegrees(50.0f));
                matrices.mulPose(Axis.YP.rotationDegrees(-30.0f * (1.0f - g) - 30.0f));
                matrices.mulPose(Axis.ZP.rotationDegrees(110.0f));
                translateBackFromViewModel(matrices, handView, false);
            }
            case HookForward -> {
                applyEquipYDelta(matrices, 0.0f, equipProgress);
                translateToViewModel(matrices, handView, false);
                matrices.mulPose(Axis.XP.rotationDegrees(50.0f));
                matrices.mulPose(Axis.YP.rotationDegrees(-60.0f * g - 50.0f));
                matrices.mulPose(Axis.ZP.rotationDegrees(110.0f));
                translateBackFromViewModel(matrices, handView, false);
            }
            case HookVertical -> {
                applyEquipYDelta(matrices, 0.0f, equipProgress);
                translateToViewModel(matrices, handView, false);
                matrices.mulPose(Axis.XP.rotationDegrees(50.0f));
                matrices.mulPose(Axis.YP.rotationDegrees(-60.0f));
                matrices.mulPose(Axis.ZP.rotationDegrees(110.0f + 20.0f * g));
                translateBackFromViewModel(matrices, handView, false);
            }
            case Stab -> {
                applyEquipYDelta(matrices, 0.0f, equipProgress);
                matrices.translate(0.0f, 0.0f, -g / 4.0f);
                translateToViewModel(matrices, handView, false);
                matrices.mulPose(Axis.XP.rotationDegrees(-120.0f));
                translateBackFromViewModel(matrices, handView, false);
            }
            case Twist -> {
                applyEquipYDelta(matrices, 0.0f, equipProgress);
                translateToViewModel(matrices, handView, false);
                matrices.mulPose(Axis.XP.rotationDegrees(-Mth.sin(progress * 3.0f) * 60.0f));
                matrices.mulPose(Axis.ZP.rotationDegrees(-60.0f * g));
                translateBackFromViewModel(matrices, handView, false);
            }
            case WiredStab -> {
                float xDelta = 0.56f - dir * 0.56f;
                float yDelta = -0.5f - equipProgress * 0.2f - (-0.52f - equipProgress * 0.6f);
                float zDelta = 0.02000004f;
                matrices.translate(xDelta, yDelta, zDelta);
                translateToViewModel(matrices, handView, false);
                matrices.mulPose(Axis.YP.rotationDegrees(45.0f));
                matrices.mulPose(Axis.XP.rotationDegrees(g * -85.0f));
                matrices.translate(-0.1f, 0.28f, 0.2f);
                matrices.mulPose(Axis.XP.rotationDegrees(-85.0f));
                translateBackFromViewModel(matrices, handView, false);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /**
     * Compute the custom swing transform for the given arm and swing progress.
     * Returns an array of {rotX, rotY, rotZ} in degrees plus translation, or null
     * to keep the vanilla swing.
     */
    public SwingPose computeSwing(HumanoidArm arm, float progress) {
        Mode m = mode.getValue();
        float speedMul = speed.getValue().floatValue();

        float dir = arm == HumanoidArm.RIGHT ? 1.0f : -1.0f;
        float sp = clamp(progress * speedMul, 0.0f, 1.0f);
        float a = arc.getValue().floatValue();

        // Vanilla look, but scaled by the speed multiplier.
        if (m == Mode.Vanilla) {
            if (speedMul == 1.0f) return null;
            return vanillaPose(dir, sp, a);
        }

        float rx, ry, rz;
        switch (m) {
            case Old:
                rx = -80.0f * quad(sp) * a * dir;
                ry = 45.0f * quad(sp) * a * dir;
                rz = -20.0f * quad(sp) * a * dir;
                break;
            case Smooth:
                float s = sin(sp * 3.1415927f);
                rx = -115.0f * s * a * dir;
                ry = 45.0f * s * a * dir;
                rz = -25.0f * s * a * dir;
                break;
            case Big:
                float big = sqrt(sp);
                rx = -160.0f * big * a * dir;
                ry = 65.0f * big * a * dir;
                rz = -40.0f * big * a * dir;
                break;
            case Slide:
                rx = -25.0f * sin(sp * 3.1415927f) * dir;
                ry = -15.0f * dir;
                rz = 0.0f;
                return new SwingPose(rx, ry, rz, 0.55f * (sp - 0.5f) * 2.0f * dir, 0.0f, -0.1f * sp * dir);
            default:
                return null;
        }
        return new SwingPose(rx, ry, rz, 0.0f, 0.0f, 0.0f);
    }

    // Reproduce the vanilla swing arm rotation so Speed works without changing the look.
    private SwingPose vanillaPose(float dir, float sp, float a) {
        float f5_rot = sin(sp * sp * 3.1415927f);
        float f6_rot = sin(sqrt(sp) * 3.1415927f);
        float rotY = dir * (45.0f + f5_rot * -20.0f) * a;
        float rotZ = dir * f6_rot * -20.0f * a;
        float rotX = f6_rot * -80.0f * a;
        return new SwingPose(rotX, rotY, rotZ, 0.0f, 0.0f, 0.0f);
    }

    /** Transform the pose stack with the computed swing. */
    public void apply(PoseStack matrices, HumanoidArm arm, float progress) {
        SwingPose p = computeSwing(arm, progress);
        if (p == null) return;
        if (p.tx != 0 || p.ty != 0 || p.tz != 0)
            matrices.translate(p.tx, p.ty, p.tz);
        if (p.rotX != 0) matrices.mulPose(Axis.XP.rotationDegrees(p.rotX));
        if (p.rotY != 0) matrices.mulPose(Axis.YP.rotationDegrees(p.rotY));
        if (p.rotZ != 0) matrices.mulPose(Axis.ZP.rotationDegrees(p.rotZ));
    }

    public static class SwingPose {
        public final float rotX, rotY, rotZ, tx, ty, tz;
        public SwingPose(float rx, float ry, float rz, float tx, float ty, float tz) {
            this.rotX = rx; this.rotY = ry; this.rotZ = rz;
            this.tx = tx; this.ty = ty; this.tz = tz;
        }
    }

    private static void applyEquipYDelta(PoseStack matrices, float targetProgress, float currentProgress) {
        matrices.translate(0.0f, -0.6f * (targetProgress - currentProgress), 0.0f);
    }

    private static boolean usesLeftArmVanillaSwing(Mode mode) {
        return switch (mode) {
            case Side, Hook, HookForward, HookVertical, Twist, WiredStab -> true;
            default -> false;
        };
    }

    private static void applyVanillaSwingRotation(PoseStack matrices, HumanoidArm arm, float progress) {
        float dir = arm == HumanoidArm.RIGHT ? 1.0f : -1.0f;
        float f = Mth.sin(progress * progress * (float) Math.PI);
        float g = Mth.sin(Mth.sqrt(progress) * (float) Math.PI);
        matrices.mulPose(Axis.YP.rotationDegrees(dir * (45.0f + f * -20.0f)));
        matrices.mulPose(Axis.ZP.rotationDegrees(dir * g * -20.0f));
        matrices.mulPose(Axis.XP.rotationDegrees(g * -80.0f));
        matrices.mulPose(Axis.YP.rotationDegrees(dir * -45.0f));
    }

    private static void translateToViewModel(PoseStack matrices, HandViewModule handView, boolean leftArmFallback) {
        if (handView == null || !handView.isEnabled()) return;
        float x = handView.mainPosX.getValue().floatValue();
        float y = handView.mainPosY.getValue().floatValue();
        float z = handView.mainPosZ.getValue().floatValue();
        matrices.translate(leftArmFallback ? -x : x, y, z);
    }

    private static void translateBackFromViewModel(PoseStack matrices, HandViewModule handView, boolean leftArmFallback) {
        if (handView == null || !handView.isEnabled()) return;
        float x = handView.mainPosX.getValue().floatValue();
        float y = handView.mainPosY.getValue().floatValue();
        float z = handView.mainPosZ.getValue().floatValue();
        matrices.translate(leftArmFallback ? x : -x, -y, -z);
    }

    private static float clamp(float v, float min, float max) {
        return v < min ? min : (v > max ? max : v);
    }
    private static float quad(float v) { return v * v; }
    private static float sqrt(float v) { return (float) Math.sqrt(v); }
    private static float sin(float v) { return (float) Math.sin(v); }
}
//?}
