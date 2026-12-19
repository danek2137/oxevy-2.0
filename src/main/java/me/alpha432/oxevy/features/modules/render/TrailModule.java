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
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import me.alpha432.oxevy.event.impl.render.Render3DEvent;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;
import me.alpha432.oxevy.util.CameraUtil;
import me.alpha432.oxevy.util.render.Layers;
import me.alpha432.oxevy.util.render.RenderUtil;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.RenderPipelines;
//? if >= 1.21.11 && < 26.3 {
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
//? if >= 1.21.11 {
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
//?}
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

//? if >= 26.3 {
/*
public class TrailModule extends Module {
    public TrailModule() {
        super("Trail", "Renders player trails, projectile paths, and trail particles", Category.RENDER);
    }
}
*///?} else {
public class TrailModule extends Module {
    private static final int MAX_PARTICLES = 2500;
    private static final Identifier STAR_TEXTURE = Identifier.parse("oxevy:textures/particles/star.png");
    private static final Identifier BLOOM_TEXTURE = Identifier.parse("oxevy:textures/particles/firefly.png");
    private static final Identifier HEART_TEXTURE = Identifier.parse("oxevy:textures/particles/heart.png");

    public final Setting<TrailParticle> particle = mode("Particle", TrailParticle.Flame);
    public final Setting<Boolean> pauseWhenStationary = bool("PauseWhenStationary", true);
    public final Setting<Boolean> xp = bool("Xp", false);
    public final Setting<ProjectileMode> pearls = mode("Pearls", ProjectileMode.Particles);
    public final Setting<ProjectileMode> arrows = mode("Arrows", ProjectileMode.Particles);
    public final Setting<PlayerMode> players = mode("Players", PlayerMode.Trail);
    public final Setting<Boolean> onlySelf = bool("OnlySelf", false);
    public final Setting<Color> color = color("Color", new Color(-2013200640, true));
    public final Setting<Float> down = num("Down", 0.5f, 0.0f, 2.0f);
    public final Setting<Float> trailHeight = num("Height", 1.3f, 0.1f, 2.0f);
    public final Setting<Integer> speed = num("Speed", 2, 1, 20);
    public final Setting<SpriteMode> mode = mode("Mode", SpriteMode.Stars);
    public final Setting<Physics> physics = mode("Physics", Physics.Fall);
    public final Setting<Integer> starsScale = num("Scale", 3, 1, 10);
    public final Setting<Integer> amount = num("Amount", 2, 1, 5);
    public final Setting<Integer> lifeTime = num("LifeTime", 2, 1, 10);
    public final Setting<ColorMode> colorMode = mode("ColorMode", ColorMode.Sync);
    public final Setting<Color> customColor = color("Color2", new Color(575714484, true));

    private final Object stateLock = new Object();
    private final Map<UUID, Vec3> previousPlayerPositions = new HashMap<>();
    private final Map<UUID, ArrayDeque<TrailSample>> playerTrails = new HashMap<>();
    private final List<SpriteParticle> particles = new ArrayList<>();
    private Object trackedLevel;
    //? if >= 1.21.11 {
    private static RenderPipeline spritePipeline;
    private static final Map<Identifier, RenderType> TEXTURE_LAYERS = new HashMap<>();
    //?}

    public TrailModule() {
        super("Trail", "Renders player trails, projectile paths, and trail particles", Category.RENDER);
        onlySelf.setVisibility(value -> players.getValue() != PlayerMode.None);
        speed.setVisibility(value -> hasParticleEffects());
        mode.setVisibility(value -> hasParticleEffects());
        physics.setVisibility(value -> hasParticleEffects());
        starsScale.setVisibility(value -> hasParticleEffects());
        amount.setVisibility(value -> hasParticleEffects());
        lifeTime.setVisibility(value -> hasParticleEffects());
        customColor.setVisibility(value -> colorMode.getValue() == ColorMode.Custom);
    }

    @Override
    public void onToggle() {
        if (!isEnabled()) clearState();
    }

    @Override
    public void onTick() {
        if (nullCheck()) {
            clearState();
            return;
        }
        synchronized (stateLock) {
            ensureCurrentLevel();
            if (!pauseWhenStationary.getValue()
                    || mc.player.getX() != mc.player.xo
                    || mc.player.getY() != mc.player.yo
                    || mc.player.getZ() != mc.player.zo) {
                ParticleOptions type = particle.getValue().getType();
                mc.level.addParticle(type, mc.player.getX(), mc.player.getY(), mc.player.getZ(), 0, 0, 0);
            }
            updatePlayerEffects();
            updateProjectileParticles();
            updateParticles();
        }
    }

    @Override
    public void onRender3D(Render3DEvent event) {
        if (mc.level == null || mc.player == null || mc.gameRenderer == null) {
            clearState();
            return;
        }
        synchronized (stateLock) {
            ensureCurrentLevel();
            renderPlayerEffects(event);
            renderSpriteParticles(event);
        }
        renderProjectileTrails(event);
    }

    private boolean hasParticleEffects() {
        return players.getValue() == PlayerMode.Particles
                || arrows.getValue() == ProjectileMode.Particles
                || pearls.getValue() == ProjectileMode.Particles;
    }

    private void ensureCurrentLevel() {
        if (trackedLevel == mc.level) return;
        previousPlayerPositions.clear();
        playerTrails.clear();
        particles.clear();
        trackedLevel = mc.level;
    }

    private void clearState() {
        synchronized (stateLock) {
            previousPlayerPositions.clear();
            playerTrails.clear();
            particles.clear();
            trackedLevel = null;
        }
    }

    private void updatePlayerEffects() {
        PlayerMode selectedMode = players.getValue();
        if (selectedMode == PlayerMode.None) {
            previousPlayerPositions.clear();
            playerTrails.clear();
            return;
        }
        HashSet<UUID> activePlayers = new HashSet<>();
        for (Player player : mc.level.players()) {
            if (onlySelf.getValue() && player != mc.player) continue;
            UUID id = player.getUUID();
            activePlayers.add(id);
            Vec3 position = player.position();
            Vec3 previous = previousPlayerPositions.put(id, position);
            if (previous == null || !(previous.distanceToSqr(position) > 1.0E-8)) continue;
            if (selectedMode == PlayerMode.Particles) {
                for (int i = 0; i < amount.getValue(); ++i) {
                    double y = player.getY() + ThreadLocalRandom.current().nextDouble(player.getBbHeight());
                    addParticle(player.getX(), y, player.getZ());
                }
                continue;
            }
            if (!usesRibbon(selectedMode)) continue;
            ArrayDeque<TrailSample> trail = playerTrails.computeIfAbsent(id, ignored -> new ArrayDeque<>());
            trail.addLast(new TrailSample(previous, position, player.getBbHeight(), resolveColor(0)));
        }
        previousPlayerPositions.keySet().removeIf(id -> !activePlayers.contains(id));
        playerTrails.keySet().removeIf(id -> !activePlayers.contains(id));
        Iterator<Map.Entry<UUID, ArrayDeque<TrailSample>>> trails = playerTrails.entrySet().iterator();
        while (trails.hasNext()) {
            ArrayDeque<TrailSample> trail = trails.next().getValue();
            trail.removeIf(TrailSample::tick);
            if (trail.isEmpty()) trails.remove();
        }
    }

    private static boolean usesRibbon(PlayerMode selectedMode) {
        return selectedMode == PlayerMode.Trail || selectedMode == PlayerMode.Cute || selectedMode == PlayerMode.Tail;
    }

    //? if >= 1.21.11 {
    private void updateProjectileParticles() {
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.getDeltaMovement().lengthSqr() < 1.0E-5) continue;
            if (entity instanceof AbstractArrow && arrows.getValue() == ProjectileMode.Particles) {
                spawnProjectileParticles(entity);
                continue;
            }
            if (entity instanceof ThrownEnderpearl && pearls.getValue() == ProjectileMode.Particles) {
                spawnProjectileParticles(entity);
            }
        }
    }
    //?}
    //? if < 1.21.11 {
    /*
    private void updateProjectileParticles() {
    }
    *///?}

    private void spawnProjectileParticles(Entity entity) {
        for (int i = 0; i < 5; ++i) {
            addParticle(entity.getX(), entity.getY(), entity.getZ());
        }
    }

    private void addParticle(double x, double y, double z) {
        if (particles.size() >= MAX_PARTICLES) particles.remove(0);
        particles.add(new SpriteParticle(x, y, z));
    }

    private void updateParticles() {
        long now = System.currentTimeMillis();
        long lifetime = lifeTime.getValue() * 1000L;
        Iterator<SpriteParticle> iterator = particles.iterator();
        while (iterator.hasNext()) {
            SpriteParticle particle = iterator.next();
            if (now - particle.createdAt >= lifetime) {
                iterator.remove();
                continue;
            }
            particle.tick();
        }
    }

    private Color resolveColor(int offset) {
        if (colorMode.getValue() == ColorMode.Custom) return customColor.getValue();
        int hue = (int) ((System.currentTimeMillis() / 50L + offset) % 360L);
        return new Color(Color.HSBtoRGB((float) hue / 360.0f, 1.0f, 1.0f));
    }

    private void renderPlayerEffects(Render3DEvent event) {
        switch (players.getValue().ordinal()) {
            case 0 -> renderRibbonTrails(event, false);
            case 2 -> renderRibbonTrails(event, true);
            case 3 -> renderTailSprites(event);
            default -> {
            }
        }
    }

    private void renderRibbonTrails(Render3DEvent event, boolean cute) {
        if (playerTrails.values().stream().noneMatch(trail -> !trail.isEmpty())) return;
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        PoseStack.Pose pose = event.getMatrix().last();
        Vec3 camera = RenderUtil.getCameraPos();
        Color[] cuteColors = {new Color(69, 221, 255), new Color(248, 139, 160), Color.WHITE, new Color(248, 139, 160), new Color(69, 221, 255)};
        for (Map.Entry<UUID, ArrayDeque<TrailSample>> entry : playerTrails.entrySet()) {
            if (onlySelf.getValue() && !entry.getKey().equals(mc.player.getUUID())) continue;
            for (TrailSample sample : entry.getValue()) {
                float fade = sample.animation(event.getDelta());
                Vec3 from = sample.from;
                Vec3 to = sample.to;
                if (cute) {
                    float step = sample.playerHeight / cuteColors.length;
                    for (int band = 0; band < cuteColors.length; ++band) {
                        int alpha = Math.round(color.getValue().getAlpha() * fade);
                        int rgba = withAlpha(cuteColors[band].getRGB(), alpha);
                        float y0 = step * band;
                        float y1 = step * (band + 1);
                        addRibbonQuad(buffer, pose, camera, from.add(0.0, y0, 0.0), to.add(0.0, y0, 0.0), to.add(0.0, y1, 0.0), from.add(0.0, y1, 0.0), rgba);
                    }
                    continue;
                }
                int alpha = Math.round(color.getValue().getAlpha() * fade);
                int rgba = withAlpha(sample.color.getRGB(), alpha);
                Vec3 fromBottom = from.add(0.0, down.getValue(), 0.0);
                Vec3 toBottom = to.add(0.0, down.getValue(), 0.0);
                Vec3 fromTop = fromBottom.add(0.0, trailHeight.getValue(), 0.0);
                Vec3 toTop = toBottom.add(0.0, trailHeight.getValue(), 0.0);
                addRibbonQuad(buffer, pose, camera, fromBottom, toBottom, toTop, fromTop, rgba);
            }
        }
        Layers.quads().draw(buffer.buildOrThrow());
    }

    private static void addRibbonQuad(BufferBuilder buffer, PoseStack.Pose pose, Vec3 camera, Vec3 first, Vec3 second, Vec3 third, Vec3 fourth, int color) {
        addWorldVertex(buffer, pose, camera, first, color);
        addWorldVertex(buffer, pose, camera, second, color);
        addWorldVertex(buffer, pose, camera, third, color);
        addWorldVertex(buffer, pose, camera, fourth, color);
    }

    private static void addWorldVertex(BufferBuilder buffer, PoseStack.Pose pose, Vec3 camera, Vec3 point, int color) {
        buffer.addVertex(pose, (float) (point.x - camera.x), (float) (point.y - camera.y), (float) (point.z - camera.z)).setColor(color);
    }

    //? if >= 1.21.11 {
    private void renderTailSprites(Render3DEvent event) {
        if (playerTrails.values().stream().noneMatch(trail -> !trail.isEmpty())) return;
        Camera camera = CameraUtil.get();
        Vec3 cameraPos = camera.position();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        PoseStack.Pose pose = event.getMatrix().last();
        for (Map.Entry<UUID, ArrayDeque<TrailSample>> entry : playerTrails.entrySet()) {
            if (onlySelf.getValue() && !entry.getKey().equals(mc.player.getUUID())) continue;
            int size = entry.getValue().size();
            int index = 0;
            for (TrailSample sample : entry.getValue()) {
                float fraction = size == 0 ? 0.0f : (float) index / size;
                Color tinted = blend(sample.color, Color.WHITE, (float) Math.pow(1.0f - fraction, 2.0));
                int alpha = Math.round(color.getValue().getAlpha() * sample.animation(event.getDelta()));
                int rgba = withAlpha(tinted.getRGB(), alpha);
                Vec3 position = sample.interpolate(event.getDelta()).add(0.0, 0.9, 0.0);
                addBillboard(buffer, pose, cameraPos, position, 0.6f, rgba);
                ++index;
            }
        }
        texturedLayer(BLOOM_TEXTURE).draw(buffer.buildOrThrow());
    }
    //?}
    //? if < 1.21.11 {
    /*
    private void renderTailSprites(Render3DEvent event) {
    }
    *///?}

    //? if >= 1.21.11 {
    private void renderSpriteParticles(Render3DEvent event) {
        if (particles.isEmpty()) return;
        Identifier texture = switch (mode.getValue().ordinal()) {
            case 1 -> BLOOM_TEXTURE;
            case 2 -> HEART_TEXTURE;
            default -> STAR_TEXTURE;
        };
        Camera camera = CameraUtil.get();
        Vec3 cameraPos = camera.position();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        PoseStack.Pose pose = event.getMatrix().last();
        long now = System.currentTimeMillis();
        float lifetime = lifeTime.getValue() * 1000.0f;
        float size = starsScale.getValue() / 20.0f;
        for (SpriteParticle particle : particles) {
            float age = Mth.clamp((float) (now - particle.createdAt) / lifetime, 0.0f, 1.0f);
            Color current = colorMode.getValue() == ColorMode.Sync ? resolveColor(Math.round(360.0f * age)) : customColor.getValue();
            int alpha = Math.round(current.getAlpha() * (1.0f - age));
            int rgba = withAlpha(current.getRGB(), alpha);
            addBillboard(buffer, pose, cameraPos, particle.interpolate(event.getDelta()), size, rgba);
        }
        texturedLayer(texture).draw(buffer.buildOrThrow());
    }
    //?}
    //? if < 1.21.11 {
    /*
    private void renderSpriteParticles(Render3DEvent event) {
    }
    *///?}

    private static void addBillboard(BufferBuilder buffer, PoseStack.Pose pose, Vec3 camera, Vec3 center, float size, int color) {
        Vec3 up = new Vec3(0.0, 1.0, 0.0);
        Vec3 look = camera.subtract(center).normalize();
        Vec3 right = look.cross(up).normalize();
        if (right.lengthSqr() < 1.0E-6) {
            up = new Vec3(0.0, 0.0, 1.0);
            right = look.cross(up).normalize();
        }
        Vec3 billboardUp = right.cross(look).normalize();
        Vec3 bottomLeft = center.subtract(right.scale(size)).subtract(billboardUp.scale(size));
        Vec3 bottomRight = center.add(right.scale(size)).subtract(billboardUp.scale(size));
        Vec3 topRight = center.add(right.scale(size)).add(billboardUp.scale(size));
        Vec3 topLeft = center.subtract(right.scale(size)).add(billboardUp.scale(size));
        addTexturedVertex(buffer, pose, camera, bottomLeft, 0.0f, 1.0f, color);
        addTexturedVertex(buffer, pose, camera, bottomRight, 1.0f, 1.0f, color);
        addTexturedVertex(buffer, pose, camera, topRight, 1.0f, 0.0f, color);
        addTexturedVertex(buffer, pose, camera, topLeft, 0.0f, 0.0f, color);
    }

    private static void addTexturedVertex(BufferBuilder buffer, PoseStack.Pose pose, Vec3 camera, Vec3 point, float u, float v, int color) {
        buffer.addVertex(pose, (float) (point.x - camera.x), (float) (point.y - camera.y), (float) (point.z - camera.z)).setUv(u, v).setColor(color);
    }

    //? if >= 1.21.11 {
    private static RenderPipeline spritePipeline() {
        if (spritePipeline == null) {
            spritePipeline = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation("pipeline/oxevy_trail_sprites")
                    .withVertexShader("core/position_tex_color")
                    .withFragmentShader("core/position_tex_color")
                    .withSampler("Sampler0")
                    .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withCull(false)
                    .build();
        }
        return spritePipeline;
    }

    private static RenderType texturedLayer(Identifier texture) {
        return TEXTURE_LAYERS.computeIfAbsent(texture, id -> {
            String path = id.getPath();
            String registryName = "trail_" + path.substring(path.lastIndexOf('/') + 1).replace(".png", "");
            Identifier loaded = RenderUtil.loadTextureFromResources(id, registryName);
            Identifier bound = loaded != null ? loaded : id;
            String name = "oxevy_trail_" + bound.getPath().replace('/', '_');
            return RenderType.create(name, RenderSetup.builder(spritePipeline()).withTexture("Sampler0", bound).createRenderSetup());
        });
    }
    //?}

    //? if >= 1.21.11 {
    private void renderProjectileTrails(Render3DEvent event) {
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof AbstractArrow && arrows.getValue() == ProjectileMode.Trail) {
                renderProjectileTrajectory(event, entity);
                continue;
            }
            if (entity instanceof ThrownEnderpearl && pearls.getValue() == ProjectileMode.Trail) {
                renderProjectileTrajectory(event, entity);
                continue;
            }
            if (entity instanceof ThrownExperienceBottle && xp.getValue()) {
                renderProjectileTrajectory(event, entity);
            }
        }
    }
    //?}
    //? if < 1.21.11 {
    /*
    private void renderProjectileTrails(Render3DEvent event) {
    }
    *///?}

    //? if >= 1.21.11 {
    private void renderProjectileTrajectory(Render3DEvent event, Entity projectile) {
        List<Vec3> points = calculateTrajectory(projectile);
        if (points.size() < 2) return;
        Vec3 camera = RenderUtil.getCameraPos();
        PoseStack.Pose pose = event.getMatrix().last();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_LINE_WIDTH);
        for (int i = 1; i < points.size(); ++i) {
            int alpha = Mth.clamp(Math.round(255.0f * (i / 8.0f)), 0, 255);
            int rgba = withAlpha(resolveColor(i * 5).getRGB(), alpha);
            Vec3 from = points.get(i - 1);
            Vec3 to = points.get(i);
            buffer.addVertex(pose, (float) (from.x - camera.x), (float) (from.y - camera.y), (float) (from.z - camera.z)).setColor(rgba).setLineWidth(1.5f);
            buffer.addVertex(pose, (float) (to.x - camera.x), (float) (to.y - camera.y), (float) (to.z - camera.z)).setColor(rgba).setLineWidth(1.5f);
        }
        Layers.linesDepth().draw(buffer.buildOrThrow());
    }

    private List<Vec3> calculateTrajectory(Entity projectile) {
        List<Vec3> path = new ArrayList<>();
        Vec3 position = projectile.position();
        Vec3 motion = projectile.getDeltaMovement();
        path.add(position);
        for (int i = 0; i < 300; ++i) {
            Vec3 previous = position;
            position = position.add(motion);
            path.add(position);
            BlockPos blockPos = BlockPos.containing(position.x, position.y, position.z);
            boolean inWater = mc.level.getFluidState(blockPos).is(FluidTags.WATER);
            double drag = inWater ? 0.8 : 0.99;
            double gravity = projectile instanceof AbstractArrow ? 0.05 : 0.03;
            motion = motion.scale(drag).add(0.0, -gravity, 0.0);
            BlockHitResult hit = mc.level.clip(new ClipContext(previous, position, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, projectile));
            if (hit.getType() != HitResult.Type.MISS) {
                path.set(path.size() - 1, hit.getLocation());
                break;
            }
            if (position.y <= mc.level.getMinY() || motion.lengthSqr() < 1.0E-8) break;
        }
        return path;
    }
    //?}

    private static int withAlpha(int color, int alpha) {
        return color & 0xFFFFFF | Mth.clamp(alpha, 0, 255) << 24;
    }

    private static Color blend(Color from, Color to, float amount) {
        float t = Mth.clamp(amount, 0.0f, 1.0f);
        int r = Math.round(Mth.lerp(t, from.getRed(), to.getRed()));
        int g = Math.round(Mth.lerp(t, from.getGreen(), to.getGreen()));
        int b = Math.round(Mth.lerp(t, from.getBlue(), to.getBlue()));
        int a = Math.round(Mth.lerp(t, from.getAlpha(), to.getAlpha()));
        return new Color(r, g, b, a);
    }

    public enum TrailParticle {
        Flame(ParticleTypes.FLAME),
        Heart(ParticleTypes.HEART),
        SoulFlame(ParticleTypes.SOUL_FIRE_FLAME),
        CampfireSmoke(ParticleTypes.CAMPFIRE_COSY_SMOKE),
        Lava(ParticleTypes.LAVA),
        Portal(ParticleTypes.PORTAL),
        EndRod(ParticleTypes.END_ROD),
        Totem(ParticleTypes.TOTEM_OF_UNDYING),
        Note(ParticleTypes.NOTE),
        ElectricSpark(ParticleTypes.ELECTRIC_SPARK),
        GlowSquidInk(ParticleTypes.GLOW_SQUID_INK),
        Cherry(ParticleTypes.CHERRY_LEAVES);

        private final ParticleOptions type;

        TrailParticle(ParticleOptions type) {
            this.type = type;
        }

        public ParticleOptions getType() {
            return type;
        }
    }

    public enum ProjectileMode {
        Trail,
        Particles,
        None
    }

    public enum PlayerMode {
        Trail,
        Particles,
        Cute,
        Tail,
        None
    }

    public enum SpriteMode {
        Stars,
        Bloom,
        Hearts
    }

    public enum Physics {
        Fall,
        Fly
    }

    public enum ColorMode {
        Custom,
        Sync
    }

    private static final class TrailSample {
        private final Vec3 from;
        private final Vec3 to;
        private final float playerHeight;
        private final Color color;
        private int ticks = 30;
        private int previousTicks = 30;

        private TrailSample(Vec3 from, Vec3 to, float playerHeight, Color color) {
            this.from = from;
            this.to = to;
            this.playerHeight = playerHeight;
            this.color = color;
        }

        private Vec3 interpolate(float delta) {
            return new Vec3(Mth.lerp(delta, from.x, to.x), Mth.lerp(delta, from.y, to.y), Mth.lerp(delta, from.z, to.z));
        }

        private float animation(float delta) {
            return Mth.clamp((previousTicks + (ticks - previousTicks) * delta) / 10.0f, 0.0f, 1.0f);
        }

        private boolean tick() {
            previousTicks = ticks;
            return ticks-- <= 0;
        }
    }

    private final class SpriteParticle {
        private double x;
        private double y;
        private double z;
        private double previousX;
        private double previousY;
        private double previousZ;
        private double motionX;
        private double motionY;
        private double motionZ;
        private final long createdAt = System.currentTimeMillis();

        private SpriteParticle(double x, double y, double z) {
            this.x = this.previousX = x;
            this.y = this.previousY = y;
            this.z = this.previousZ = z;
            double range = speed.getValue() / 200.0;
            ThreadLocalRandom random = ThreadLocalRandom.current();
            motionX = random.nextDouble(-range, range);
            motionY = random.nextDouble(-range, range);
            motionZ = random.nextDouble(-range, range);
        }

        private void tick() {
            previousX = x;
            previousY = y;
            previousZ = z;
            x += motionX;
            y += motionY;
            z += motionZ;
            double size = starsScale.getValue() / 10.0;
            if (isSolid(x, y - size, z)) {
                motionY = -motionY / 1.1;
            } else if (isSolid(x, y, z) || isSolid(x - size, y, z - size) || isSolid(x + size, y, z + size)
                    || isSolid(x + size, y, z - size) || isSolid(x - size, y, z + size) || isSolid(x + size, y, z)
                    || isSolid(x - size, y, z) || isSolid(x, y, z - size) || isSolid(x, y, z + size)) {
                motionX = -motionX;
                motionZ = -motionZ;
            }
            if (physics.getValue() == Physics.Fall) motionY -= 5.0E-4;
            motionX /= 1.005;
            motionY /= 1.005;
            motionZ /= 1.005;
        }

        private Vec3 interpolate(float delta) {
            return new Vec3(Mth.lerp(delta, previousX, x), Mth.lerp(delta, previousY, y), Mth.lerp(delta, previousZ, z));
        }

        private boolean isSolid(double x, double y, double z) {
            BlockPos pos = BlockPos.containing(x, y, z);
            var blockState = mc.level.getBlockState(pos);
            return !blockState.isAir() && !blockState.getFluidState().is(FluidTags.WATER) && !blockState.getFluidState().is(FluidTags.LAVA);
        }
    }
}
//?}
