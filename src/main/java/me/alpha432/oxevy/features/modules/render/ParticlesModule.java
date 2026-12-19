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
//?}
import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import me.alpha432.oxevy.event.impl.render.Render3DEvent;
import me.alpha432.oxevy.event.system.Subscribe;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;
import me.alpha432.oxevy.util.CameraUtil;
import me.alpha432.oxevy.util.MathUtil;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.RenderPipelines;
//? if < 26.3 {
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

//? if >= 26.3 {
/*
public class ParticlesModule extends Module {
    public ParticlesModule() {
        super("Particles", "Renders ambient particles", Module.Category.RENDER);
    }
}
*///?} else {
public class ParticlesModule extends Module {
    private static final RenderPipeline PARTICLE_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
            .withLocation("pipeline/oxevy_particle_world")
            .withBlend(BlendFunction.LIGHTNING)
            .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .build();
    private static final Identifier FIREFLY = Identifier.parse("oxevy:textures/particles/firefly.png");
    private static final Identifier SNOWFLAKE = Identifier.parse("oxevy:textures/particles/snowflake.png");
    private static final Identifier STAR = Identifier.parse("oxevy:textures/particles/star.png");
    private static final Identifier HEART = Identifier.parse("oxevy:textures/particles/heart.png");
    private static final Identifier DOLLAR = Identifier.parse("oxevy:textures/particles/dollar.png");

    private final Setting<Boolean> fireFliesEnabled = this.bool("FireFlies", true);
    private final Setting<Integer> ffCount = this.num("FFCount", 50, 20, 500);
    private final Setting<Float> ffSize = this.num("FFSize", 1.0f, 0.1f, 2.0f);
    private final Setting<Mode> mode = this.mode("Mode", Mode.SnowFlake);
    private final Setting<Integer> count = this.num("Count", 300, 20, 2000);
    private final Setting<Float> size = this.num("Size", 1.0f, 0.1f, 6.0f);
    private final Setting<ColorMode> colorMode = this.mode("ColorMode", ColorMode.Sync);
    private final Setting<Color> color = this.color("Color", 255, 255, 255, 255);
    private final Setting<Physics> physics = this.mode("Physics", Physics.Fly);
    private final List<Particle> fireflies = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final Map<Identifier, RenderType> texturedLayers = new HashMap<>();
    private final Object particleStateLock = new Object();
    private Object trackedLevel;

    public ParticlesModule() {
        super("Particles", "Renders ambient particles", Module.Category.RENDER);
    }

    @Override
    public void onToggle() {
        if (!isEnabled()) {
            clearParticles();
        }
    }

    @Override
    public void onTick() {
        if (mc.level == null || mc.player == null) {
            clearParticles();
            return;
        }
        synchronized (particleStateLock) {
            if (trackedLevel != mc.level) {
                fireflies.clear();
                particles.clear();
                trackedLevel = mc.level;
            }
            if (fireFliesEnabled.getValue()) {
                fireflies.removeIf(Particle::tick);
                trimToCount(fireflies, ffCount.getValue());
                while (fireflies.size() < ffCount.getValue()) {
                    fireflies.add(new Particle(
                            (float) (mc.player.getX() + randomRange(-25.0f, 25.0f)),
                            (float) (mc.player.getY() + randomRange(2.0f, 15.0f)),
                            (float) (mc.player.getZ() + randomRange(-25.0f, 25.0f)),
                            randomRange(-0.2f, 0.2f), randomRange(-0.1f, 0.1f), randomRange(-0.2f, 0.2f), true));
                }
            } else {
                fireflies.clear();
            }
            if (mode.getValue() != Mode.Off) {
                particles.removeIf(Particle::tick);
                trimToCount(particles, count.getValue());
                boolean drop = physics.getValue() == Physics.Drop;
                while (particles.size() < count.getValue()) {
                    particles.add(new Particle(
                            (float) (mc.player.getX() + randomRange(-48.0f, 48.0f)),
                            (float) (mc.player.getY() + randomRange(2.0f, 48.0f)),
                            (float) (mc.player.getZ() + randomRange(-48.0f, 48.0f)),
                            drop ? 0.0f : randomRange(-0.4f, 0.4f),
                            drop ? randomRange(-0.2f, -0.05f) : randomRange(-0.1f, 0.1f),
                            drop ? 0.0f : randomRange(-0.4f, 0.4f), false));
                }
            } else {
                particles.clear();
            }
        }
    }

    private static float randomRange(float min, float max) {
        return Mth.lerp(ThreadLocalRandom.current().nextFloat(), min, max);
    }

    private static void trimToCount(List<Particle> list, int maxCount) {
        while (list.size() > maxCount) {
            list.remove(list.size() - 1);
        }
    }

    private void clearParticles() {
        synchronized (particleStateLock) {
            fireflies.clear();
            particles.clear();
            trackedLevel = null;
        }
    }

    @Subscribe
    @Override
    public void onRender3D(Render3DEvent event) {
        if (mc.level == null || mc.player == null || mc.gameRenderer == null) {
            clearParticles();
            return;
        }
        synchronized (particleStateLock) {
            if (trackedLevel != mc.level) {
                fireflies.clear();
                particles.clear();
                trackedLevel = mc.level;
            }
            float delta = event.getDelta();
            Camera camera = CameraUtil.get();
            Vec3 cameraPosition = camera.position();
            BillboardBasis basis = billboardBasis(camera);
            PoseStack.Pose pose = event.getMatrix().last();
            long now = System.currentTimeMillis();
            boolean hasFireflyTrails = fireflies.stream().anyMatch(Particle::hasTrail);
            if (fireFliesEnabled.getValue() && hasFireflyTrails) {
                BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                for (Particle p : fireflies) {
                    p.renderFirefly(buffer, pose, cameraPosition, basis, delta, ffSize.getValue(), now);
                }
                texturedType(FIREFLY).draw(buffer.buildOrThrow());
            }
            if (mode.getValue() != Mode.Off && !particles.isEmpty()) {
                Identifier tex = switch (mode.getValue().ordinal()) {
                    case 2 -> STAR;
                    case 3 -> HEART;
                    case 4 -> DOLLAR;
                    case 5 -> FIREFLY;
                    default -> SNOWFLAKE;
                };
                BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
                for (Particle p : particles) {
                    p.render(buffer, pose, cameraPosition, basis, delta, size.getValue(), now);
                }
                texturedType(tex).draw(buffer.buildOrThrow());
            }
        }
    }

    private RenderType texturedType(Identifier texture) {
        return texturedLayers.computeIfAbsent(texture, tex -> RenderType.create(
                "oxevy_particle_" + tex.getPath().replace('/', '_').replace('.', '_'),
                RenderSetup.builder(PARTICLE_PIPELINE).withTexture("Sampler0", tex).createRenderSetup()));
    }

    private int resolveColor(Particle particle, long now) {
        if (colorMode.getValue() == ColorMode.Custom) {
            return color.getValue().getRGB();
        }
        float hue = (now % 3600L) / 3600.0f + particle.age * 0.01f;
        return Color.HSBtoRGB(hue, 1.0f, 1.0f);
    }

    private static int withAlpha(int color, int alpha) {
        return color & 0xFFFFFF | Mth.clamp(alpha, 0, 255) << 24;
    }

    private static void addBillboard(BufferBuilder buffer, PoseStack.Pose pose, Vec3 cameraPosition, Vec3 center, float size, int color, BillboardBasis basis) {
        float halfSize = size / 2.0f;
        float cx = (float) (center.x - cameraPosition.x);
        float cy = (float) (center.y - cameraPosition.y);
        float cz = (float) (center.z - cameraPosition.z);
        float rx = basis.rightX * halfSize;
        float ry = basis.rightY * halfSize;
        float rz = basis.rightZ * halfSize;
        float ux = basis.upX * halfSize;
        float uy = basis.upY * halfSize;
        float uz = basis.upZ * halfSize;
        addTexturedVertex(buffer, pose, cx - rx - ux, cy - ry - uy, cz - rz - uz, 0.0f, 1.0f, color);
        addTexturedVertex(buffer, pose, cx + rx - ux, cy + ry - uy, cz + rz - uz, 1.0f, 1.0f, color);
        addTexturedVertex(buffer, pose, cx + rx + ux, cy + ry + uy, cz + rz + uz, 1.0f, 0.0f, color);
        addTexturedVertex(buffer, pose, cx - rx + ux, cy - ry + uy, cz - rz + uz, 0.0f, 0.0f, color);
    }

    private static void addTexturedVertex(BufferBuilder buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v, int color) {
        buffer.addVertex(pose, x, y, z).setUv(u, v).setColor(color);
    }

    private static BillboardBasis billboardBasis(Camera camera) {
        Vector3f left = camera.rotation().transform(new Vector3f(-1.0f, 0.0f, 0.0f)).negate();
        Vector3f up = camera.rotation().transform(new Vector3f(0.0f, 1.0f, 0.0f));
        return new BillboardBasis(left.x, left.y, left.z, up.x, up.y, up.z);
    }

    public enum Mode {
        Off,
        SnowFlake,
        Stars,
        Hearts,
        Dollars,
        Bloom
    }

    public enum ColorMode {
        Custom,
        Sync
    }

    public enum Physics {
        Drop,
        Fly
    }

    private class Particle {
        float prevX;
        float prevY;
        float prevZ;
        float x;
        float y;
        float z;
        float mx;
        float my;
        float mz;
        int age;
        int maxAge;
        final boolean firefly;
        private ArrayDeque<FireflyTrail> trail;

        Particle(float x, float y, float z, float mx, float my, float mz, boolean firefly) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.prevX = x;
            this.prevY = y;
            this.prevZ = z;
            this.mx = mx;
            this.my = my;
            this.mz = mz;
            this.firefly = firefly;
            this.maxAge = this.age = MathUtil.getRandom(100, 300);
        }

        boolean tick() {
            // CFR's GOTO target: a missing player falls in with the near/blocked case, not the far case.
            boolean tooFar = mc.player != null && mc.player.distanceToSqr(this.x, this.y, this.z) > (this.firefly ? 100 : 4096);
            if (tooFar) {
                this.age -= this.firefly ? 4 : 8;
            } else if (this.firefly && mc.level != null && !mc.level.getBlockState(BlockPos.containing(this.x, this.y, this.z)).isAir()) {
                this.age -= 8;
            } else {
                --this.age;
            }
            if (this.age < 0) {
                return true;
            }
            this.prevX = this.x;
            this.prevY = this.y;
            this.prevZ = this.z;
            this.x += this.mx;
            this.y += this.my;
            this.z += this.mz;
            if (this.firefly) {
                this.mx *= 0.99f;
                this.my *= 0.99f;
                this.mz *= 0.99f;
                if (this.trail == null) {
                    this.trail = new ArrayDeque<>();
                }
                this.trail.removeIf(FireflyTrail::tick);
                this.trail.addLast(new FireflyTrail(this, this.prevX, this.prevY, this.prevZ, this.x, this.y, this.z));
                if (this.trail.size() > 10) {
                    this.trail.removeFirst();
                }
            } else {
                this.mx *= 0.9f;
                this.mz *= 0.9f;
                if (physics.getValue() == Physics.Fly) {
                    this.my *= 0.9f;
                }
                this.my -= 0.001f;
            }
            return false;
        }

        void render(BufferBuilder buffer, PoseStack.Pose pose, Vec3 cameraPosition, BillboardBasis basis, float delta, float spriteSize, long now) {
            Vec3 position = new Vec3(Mth.lerp(delta, this.prevX, this.x), Mth.lerp(delta, this.prevY, this.y), Mth.lerp(delta, this.prevZ, this.z));
            int color = resolveColor(this, now);
            int alpha = Math.round(255.0f * Mth.clamp((float) this.age / this.maxAge, 0.0f, 1.0f));
            addBillboard(buffer, pose, cameraPosition, position, spriteSize, withAlpha(color, alpha), basis);
        }

        void renderFirefly(BufferBuilder buffer, PoseStack.Pose pose, Vec3 cameraPosition, BillboardBasis basis, float delta, float spriteSize, long now) {
            if (this.trail == null || this.trail.isEmpty()) {
                return;
            }
            float particleAlpha = Mth.clamp((float) this.age / this.maxAge, 0.0f, 1.0f);
            int color = resolveColor(this, now);
            for (FireflyTrail segment : this.trail) {
                int alpha = Math.round(255.0f * particleAlpha * segment.animation(delta));
                addBillboard(buffer, pose, cameraPosition, segment.interpolate(delta), spriteSize, withAlpha(color, alpha), basis);
            }
        }

        boolean hasTrail() {
            return this.trail != null && !this.trail.isEmpty();
        }

        private class FireflyTrail {
            private final Vec3 from;
            private final Vec3 to;
            private int ticks = 10;
            private int previousTicks = 10;

            private FireflyTrail(Particle particle, float fromX, float fromY, float fromZ, float toX, float toY, float toZ) {
                this.from = new Vec3(fromX, fromY, fromZ);
                this.to = new Vec3(toX, toY, toZ);
            }

            private Vec3 interpolate(float delta) {
                return new Vec3(Mth.lerp(delta, this.from.x, this.to.x), Mth.lerp(delta, this.from.y, this.to.y), Mth.lerp(delta, this.from.z, this.to.z));
            }

            private float animation(float delta) {
                return Mth.clamp((this.previousTicks + (this.ticks - this.previousTicks) * delta) / 10.0f, 0.0f, 1.0f);
            }

            private boolean tick() {
                this.previousTicks = this.ticks;
                return this.ticks-- <= 0;
            }
        }
    }

    private record BillboardBasis(float rightX, float rightY, float rightZ, float upX, float upY, float upZ) {
    }
}
//?}
