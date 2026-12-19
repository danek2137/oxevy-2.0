package me.alpha432.oxevy.features.modules.render;

//? if < 26.3 {
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
//?}
import java.awt.Color;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import me.alpha432.oxevy.event.impl.render.Render3DEvent;
import me.alpha432.oxevy.event.system.Subscribe;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;
import me.alpha432.oxevy.util.CameraUtil;
import me.alpha432.oxevy.util.models.Timer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.RenderPipelines;
//? if >= 1.21.11 && < 26.3 {
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
//?}
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

//? if >= 26.3 {
/*
public class JumpCircleModule extends Module {
    public JumpCircleModule() {
        super("JumpCircle", "Renders a circle when jumping", Category.RENDER);
    }
}
*///?} else {
public class JumpCircleModule extends Module {
    private final Setting<Mode> mode = this.mode("Mode", Mode.Default);
    private final Setting<Boolean> easeOut = this.bool("EaseOut", true);
    private final Setting<Float> rotateSpeed = this.num("RotateSpeed", 2.0f, 0.5f, 5.0f);
    private final Setting<Float> circleScale = this.num("CircleScale", 1.0f, 0.5f, 5.0f);
    private final Setting<Boolean> onlySelf = this.bool("OnlySelf", false);
    private final Setting<Color> color = this.color("Color", 255, 255, 255, 255);
    private final List<Circle> circles = new CopyOnWriteArrayList<>();
    private final Set<UUID> groundedPlayers = new HashSet<>();
    private final Map<UUID, Vec3> lastGroundPositions = new HashMap<>();
    private Object trackedLevel;

    private static final Identifier DEFAULT_CIRCLE = Identifier.parse("oxevy:textures/particles/circle.png");
    private static final Identifier BUBBLE = Identifier.parse("oxevy:textures/particles/hitbubble.png");
    //? if >= 1.21.11 {
    private static final RenderPipeline JUMP_CIRCLE_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation("pipeline/oxevy_jump_circle")
            .withBlend(BlendFunction.TRANSLUCENT)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .build();
    private static final RenderType DEFAULT_CIRCLE_LAYER = texturedLayer("oxevy_jump_circle_default", DEFAULT_CIRCLE);
    private static final RenderType PORTAL_CIRCLE_LAYER = texturedLayer("oxevy_jump_circle_portal", BUBBLE);
    //?}

    public JumpCircleModule() {
        super("JumpCircle", "Renders a circle when jumping", Category.RENDER);
    }

    @Override
    public void onToggle() {
        if (!isEnabled()) {
            clearState();
        }
    }

    @Override
    public void onTick() {
        if (mc.level == null || mc.player == null) {
            clearState();
            return;
        }
        if (trackedLevel != mc.level) {
            clearState();
            trackedLevel = mc.level;
        }
        Set<UUID> activePlayers = new HashSet<>();
        for (Player pl : mc.level.players()) {
            if (onlySelf.getValue() && pl != mc.player) continue;
            UUID id = pl.getUUID();
            activePlayers.add(id);
            boolean wasGrounded = groundedPlayers.contains(id);
            if (pl.onGround()) {
                groundedPlayers.add(id);
                lastGroundPositions.put(id, pl.position());
                continue;
            }
            groundedPlayers.remove(id);
            Vec3 takeoff = lastGroundPositions.getOrDefault(id, new Vec3(pl.getX(), pl.yo, pl.getZ()));
            boolean rising = pl.getDeltaMovement().y > 0.0 || pl.getY() > takeoff.y + 1.0E-4;
            if (wasGrounded && rising) {
                Timer timer = new Timer();
                timer.reset();
                boolean useEaseOut = easeOut.getValue();
                long lifetime = useEaseOut ? 5000L : 6000L;
                circles.add(new Circle(takeoff.add(0.0, 0.001, 0.0), id, timer, lifetime, useEaseOut));
            }
            lastGroundPositions.remove(id);
        }
        groundedPlayers.removeIf(id -> !activePlayers.contains(id));
        lastGroundPositions.keySet().removeIf(id -> !activePlayers.contains(id));
        circles.removeIf(circle -> circle.timer.passedMs(circle.lifetimeMs));
    }

    //? if >= 1.21.11 {
    @Subscribe
    @Override
    public void onRender3D(Render3DEvent event) {
        if (mc.level == null || mc.player == null || mc.gameRenderer == null || circles.isEmpty()) {
            return;
        }
        Camera camera = CameraUtil.get();
        Vec3 cameraPosition = camera.position();
        RenderType layer = mode.getValue() == Mode.Portal ? PORTAL_CIRCLE_LAYER : DEFAULT_CIRCLE_LAYER;
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        PoseStack matrices = event.getMatrix();
        int rendered = 0;
        for (Circle c : circles) {
            if (onlySelf.getValue() && !mc.player.getUUID().equals(c.owner)) continue;
            long passed = c.timer.getPassedTimeMs();
            float progress = Mth.clamp((float) passed / (float) c.lifetimeMs, 0.0f, 1.0f);
            float growth = c.easeOut ? 1.0f - (float) Math.pow(1.0f - progress, 4.0) : progress;
            float radius = circleScale.getValue() * growth;
            if (radius <= 0.001f) continue;
            int alpha = Math.round(color.getValue().getAlpha() * (1.0f - progress));
            int rgba = color.getValue().getRGB() & 0xFFFFFF | Mth.clamp(alpha, 0, 255) << 24;
            float rotation = progress * rotateSpeed.getValue() * 360.0f;
            matrices.pushPose();
            try {
                matrices.translate(c.pos.x - cameraPosition.x, c.pos.y - cameraPosition.y, c.pos.z - cameraPosition.z);
                matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
                matrices.mulPose(Axis.ZP.rotationDegrees(rotation));
                PoseStack.Pose pose = matrices.last();
                buffer.addVertex(pose, -radius, radius, 0.0f).setUv(0.0f, 1.0f).setColor(rgba);
                buffer.addVertex(pose, radius, radius, 0.0f).setUv(1.0f, 1.0f).setColor(rgba);
                buffer.addVertex(pose, radius, -radius, 0.0f).setUv(1.0f, 0.0f).setColor(rgba);
                buffer.addVertex(pose, -radius, -radius, 0.0f).setUv(0.0f, 0.0f).setColor(rgba);
                ++rendered;
            } finally {
                matrices.popPose();
            }
        }
        if (rendered > 0) {
            layer.draw(buffer.buildOrThrow());
        }
    }
    //?}
    //? if < 1.21.11 {
    /*
    @Subscribe
    @Override
    public void onRender3D(Render3DEvent event) {
    }
    *///?}

    //? if >= 1.21.11 {
    private static RenderType texturedLayer(String name, Identifier texture) {
        return RenderType.create(name, RenderSetup.builder(JUMP_CIRCLE_PIPELINE)
                .withTexture("Sampler0", texture)
                .createRenderSetup());
    }
    //?}

    private void clearState() {
        groundedPlayers.clear();
        lastGroundPositions.clear();
        circles.clear();
        trackedLevel = null;
    }

    public enum Mode {
        Default,
        Portal
    }

    private static class Circle {
        private final Vec3 pos;
        private final UUID owner;
        private final Timer timer;
        private final long lifetimeMs;
        private final boolean easeOut;

        private Circle(Vec3 pos, UUID owner, Timer timer, long lifetimeMs, boolean easeOut) {
            this.pos = pos;
            this.owner = owner;
            this.timer = timer;
            this.lifetimeMs = lifetimeMs;
            this.easeOut = easeOut;
        }
    }
}
//?}
