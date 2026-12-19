package me.alpha432.oxevy.manager;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.event.impl.render.Render2DEvent;
import me.alpha432.oxevy.event.impl.render.Render3DEvent;
import me.alpha432.oxevy.features.Feature;
import me.alpha432.oxevy.features.commands.ModuleCommand;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.modules.baritone.*;
import me.alpha432.oxevy.features.modules.client.*;
import me.alpha432.oxevy.features.modules.combat.*;
import me.alpha432.oxevy.features.modules.hud.*;
import me.alpha432.oxevy.features.modules.misc.*;
import me.alpha432.oxevy.features.modules.movement.*;
import me.alpha432.oxevy.features.modules.player.*;
import me.alpha432.oxevy.features.modules.render.*;
import me.alpha432.oxevy.util.ScreenUtil;
import me.alpha432.oxevy.util.traits.Jsonable;
import me.alpha432.oxevy.util.traits.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.stream.Stream;

public class ModuleManager implements Jsonable, Util {
    private static final Logger LOGGER = LoggerFactory.getLogger("ModuleManager");

    private final Map<Class<? extends Module>, Module> fastRegistry = new HashMap<>();
    private final List<Module> modules = new ArrayList<>();

    public void init() {
        // CLIENT
        register(new ClickGuiModule());
        register(new NotificationsModule());
        register(new ClientSpoof());
        register(new fakeplayer());
        register(new RPCModule());
        register(new NickChangerModule());
        register(new MacroModule());
        register(new AiMcpModule());

        // COMBAT
        register(new KillAuraModule());
        register(new AimBotModule());
        register(new BowAimbotModule());
        register(new TriggerBotModule());
        register(new CriticalsModule());
        register(new AttackSoundsModule());
        register(new KeyPearlModule());
        register(new Strafe());
        register(new AutoCobwebModule());
        register(new AutoTotemModule());
        register(new AutoTrapModule());
        register(new HitboxesModule());
        register(new ReachModule());
        register(new KomarModule());
        register(new SurroundModule());
        register(new CrystalAuraModule());
        register(new CrystalRangeModule());
        register(new AutoAttributeSwapModule());
        register(new AutoBlockModule());
        register(new AutoArmorModule());

        // HUD
        register(new MusicPlayerHudModule());
        register(new MenuWatermark());
        register(new MinimapHudModule());
        register(new MouseMovementHudModule());
        register(new DynamicIslandHudModule());

        // MISC
        register(new MCFModule());
        register(new SelfDestructModule());
        register(new AutoToolModule());
        register(new ItemPickupModule());
        register(new AutoDropModule());
        register(new AntiAFKModule());
        register(new DerpModule());
        register(new AutoReconnect());
        register(new ShulkerPreviewModule());

        // MOVEMENT
        register(new StepModule());
        register(new ReverseStepModule());
        register(new SpeedHack());
        register(new Flight());
        register(new FreeCam());
        register(new ScaffoldModule());
        register(new TimerModule());
        register(new SprintModule());
        register(new NoSlowModule());
        register(new SpiderModule());
        register(new SafeWalkModule());
        register(new BlinkModule());
        register(new AutoWalkModule());
        register(new HighJumpModule());
        register(new JesusModule());
        register(new BunnyHopModule());
        register(new ParkourModule());
        register(new NoWebModule());
        register(new AutoSwimModule());
        register(new GlideModule());
        register(new FastLadderModule());
        register(new AirstuckModule());
        register(new LongJumpModule());
        register(new NoPushModule());

        // PLAYER
        register(new FastPlaceModule());
        register(new VelocityModule());
        register(new NoFallModule());
        register(new AirPlaceModule());
        register(new AntiCobwebModule());
        register(new AutoEatModule());
        register(new FastBreakModule());
        register(new NukerModule());
        register(new AutoClickerModule());
        register(new AutoRespawnModule());
        register(new BaseFinderPlusModule());
        register(new FakeGameModeModule());

        // BARITONE
        register(new BaritoneGotoModule());
        register(new BaritoneFollowModule());
        register(new BaritoneMineModule());
        register(new BaritoneStopModule());

        // RENDER
        register(new BlockHighlightModule());
        register(new ChestESPModule());
        register(new TracerModule());
        register(new FullbrightModule());
        register(new TrajectoriesModule());
        register(new StorageESPModule());
        register(new PlayerESPModule());
        register(new MobESPModule());
        register(new ItemESPModule());
        register(new PortalESPModule());
        register(new OpenWaterESPModule());
        register(new HoleESPModule());
        register(new TrapESPModule());
        register(new BaseFinderModule());
        register(new NoFogModule());
        register(new NoHurtcamModule());
        register(new AntiBlindModule());
        register(new TrueSightModule());
        register(new HealthTagsModule());
        register(new NameTagsModule());
        register(new XRayModule());
        register(new ChunkTrailsModule());
        register(new OxevyLogoModule());
        register(new ZoomModule());
        register(new ChamsModule());
        register(new LyricsTextModule());
        register(new PopChamsModule());
        register(new LogoutSpotsModule());
        register(new FreeLookModule());
        register(new BetterTabModule());
        register(new NoRenderModule());
        register(new ESPModule());
        register(new HandViewModule());
        register(new AnimationsModule());
        register(new CameraTweaksModule());
        register(new BlockSelectionModule());
        register(new TunnelESPModule());
        register(new TrailModule());
        register(new EntityOwnerModule());
        register(new ItemPhysicsModule());
        register(new TimeChangerModule());
        register(new CustomBlockOutlineModule());
        register(new GlowingHandsModule());
        register(new CustomSkyModule());
        register(new AspectRatioModule());
        register(new CustomFOVModule());
        register(new ParticlesModule());
        register(new ShadersModule());
        register(new JumpCircleModule());
        // register(new HandsShaderModule());

        // Set default enabled modules
        NotificationsModule notifs = (NotificationsModule) getModuleByClass(NotificationsModule.class);
        if (notifs != null) {
            notifs.enable();
        }

        KillAuraModule killAura = (KillAuraModule) getModuleByClass(KillAuraModule.class);
        if (killAura != null) {
            killAura.setBind(com.mojang.blaze3d.platform.InputConstants.KEY_R);
        }

        FullbrightModule fullbright = (FullbrightModule) getModuleByClass(FullbrightModule.class);
        if (fullbright != null) {
            fullbright.enable();
        }

        MenuWatermark menuWatermark = (MenuWatermark) getModuleByClass(MenuWatermark.class);
        if (menuWatermark != null) {
            menuWatermark.enable();
        }

        SelfDestructModule selfDestruct = (SelfDestructModule) getModuleByClass(SelfDestructModule.class);
        if (selfDestruct != null) {
            selfDestruct.disable();
        }

        // The Dynamic Island is on by default; its onEnable() also starts the
        // MusicPlayer poller that feeds its now-playing view.
        DynamicIslandHudModule island = (DynamicIslandHudModule) getModuleByClass(DynamicIslandHudModule.class);
        if (island != null) {
            island.enable();
        }

        LyricsTextModule lyrics = (LyricsTextModule) getModuleByClass(LyricsTextModule.class);
        if (lyrics != null) {
            lyrics.enable();
        }

        LOGGER.info("Registered {} modules", modules.size());

        for (Module module : modules) {
            Oxevy.commandManager.register(new ModuleCommand(module));
        }

        Oxevy.configManager.addConfig(this);
    }

    public void register(Module module) {
        getModules().add(module);
        fastRegistry.put(module.getClass(), module);
    }

    public List<Module> getModules() {
        return modules;
    }

    public Stream<Module> stream() {
        return getModules().stream();
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T getModuleByClass(Class<T> clazz) {
        return (T) fastRegistry.get(clazz);
    }

    public Module getModuleByName(String name) {
        return stream().filter(m -> m.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public Module getModuleByDisplayName(String display) {
        return stream().filter(m -> m.getDisplayName().equalsIgnoreCase(display)).findFirst().orElse(null);
    }

    public List<Module> getModulesByCategory(Module.Category category) {
        return stream().filter(m -> m.getCategory() == category).toList();
    }

    public List<Module.Category> getCategories() {
        return Arrays.asList(Module.Category.values());
    }

    public void onLoad() {
        getModules().forEach(Module::onLoad);
    }

    public void onTick() {
        stream().filter(Feature::isEnabled).forEach(Module::onTick);
    }

    public void onRender2D(Render2DEvent event) {
        stream().filter(Feature::isEnabled).forEach(module -> module.onRender2D(event));
    }

    public void onRender3D(Render3DEvent event) {
        stream().filter(Feature::isEnabled).forEach(module -> module.onRender3D(event));
    }

    public void onUnload() {
        getModules().forEach(EVENT_BUS::unregister);
        getModules().forEach(Module::onUnload);
    }

    public void onKeyPressed(int key) {
        if (key <= 0) return;

        if (ScreenUtil.isOpen()) return;
        stream().filter(module -> module.getBind().getKey() == key && !module.getName().equals("ClickGui")).forEach(Module::toggle);
    }

    @Override
    public JsonElement toJson() {
        JsonObject object = new JsonObject();
        for (Module module : getModules()) {
            object.add(module.getName(), module.toJson());
        }
        return object;
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return;
        }

        JsonObject object = element.getAsJsonObject();
        for (Module module : getModules()) {
            try {
                module.fromJson(object.get(module.getName()));
            } catch (Throwable throwable) {
                LOGGER.error("Failed to load module config for {}", module.getName(), throwable);
            }
        }
    }

    @Override
    public String getFileName() {
        return "modules.json";
    }
}
