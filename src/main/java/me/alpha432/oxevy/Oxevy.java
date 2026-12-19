package me.alpha432.oxevy;

import me.alpha432.oxevy.manager.*;
import me.alpha432.oxevy.network.LocalAssetServer;
import me.alpha432.oxevy.network.OxevyNetworkManager;
import me.alpha432.oxevy.sound.OxevySounds;
import me.alpha432.oxevy.util.BuildConfig;
import me.alpha432.oxevy.util.HWID;
import me.alpha432.oxevy.util.TextUtil;
import me.alpha432.oxevy.features.Feature;
import me.alpha432.oxevy.features.gui.BanScreen;
import me.alpha432.oxevy.features.modules.Module;
//? if = 1.21.11 {
import me.alpha432.oxevy.web.ClickGuiWebBridge;
//?}
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.ModInitializer;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Oxevy implements ModInitializer, ClientModInitializer {
    /** Set by SelfDestructModule: hides all client UI and restores vanilla look. */
    public static volatile boolean selfDestructed = false;
    public static float TIMER = 1f;

    public static boolean tempDisabled = false;
    public static boolean destroyed = false;
    public static volatile boolean banned = false;
    public static java.util.Set<String> tempDisabledModules = new java.util.HashSet<>();
    public static final java.util.Set<String> bannedEnabledModules = new java.util.HashSet<>();

    public static boolean hitboxesEnabled = false;
    public static float hitboxesExpand = 1.5f;
    public static boolean hitboxesEntities = true;
    public static boolean hitboxesPlayers = true;
    public static boolean hitboxesMobs = true;

    public static final Logger LOGGER = LogManager.getLogger("Oxevy");
    public static ServerManager serverManager;
    public static ColorManager colorManager;
    public static RotationManager rotationManager;
    public static PositionManager positionManager;
    public static HoleManager holeManager;
    public static EventManager eventManager;
    public static SpeedManager speedManager;
    public static CommandManager commandManager;
    public static FriendManager friendManager;
    public static ModuleManager moduleManager;
    public static ConfigManager configManager;
    public static ContextConfigManager contextConfigManager;
    public static TargetManager targetManager;
    public static CapeManager capeManager;
    public static OxevyUsersManager oxevyUsersManager;
    public static AccountManager accountManager;
    public static ProxyManager proxyManager;
    public static ModDataManager modDataManager;

    @Override
    public void onInitialize() {
        me.alpha432.oxevy.util.SplashScreen.show(2000);

        LOGGER.info("Pre-initializing {} v{}",
                BuildConfig.NAME, BuildConfig.VERSION);
        configManager = new ConfigManager();
        eventManager = new EventManager();
        serverManager = new ServerManager();
        targetManager = new TargetManager();
        rotationManager = new RotationManager();
        positionManager = new PositionManager();
        friendManager = new FriendManager();
        oxevyUsersManager = new OxevyUsersManager();
        accountManager = new AccountManager();
        proxyManager = new ProxyManager();
        modDataManager = new ModDataManager();
        colorManager = new ColorManager();
        commandManager = new CommandManager();
        moduleManager = new ModuleManager();
        speedManager = new SpeedManager();
        holeManager = new HoleManager();
        capeManager = new CapeManager();

        TextUtil.init();
    }

    @Override
    public void onInitializeClient() {
        LOGGER.info("Initializing {}", BuildConfig.NAME);

        long startTime = System.nanoTime();

        OxevySounds.init();
        eventManager.init();
        commandManager.init();
        moduleManager.init();
        friendManager.init();
        oxevyUsersManager.init();
        accountManager.init();
        proxyManager.init();
        OxevyNetworkManager.init();
        LocalAssetServer.start();
        initMcef();

        configManager.addConfig(capeManager);
        configManager.load();
        contextConfigManager = new ContextConfigManager(configManager, moduleManager);
        colorManager.init();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            //? if = 1.21.11 {
            ClickGuiWebBridge.stop();
            Minecraft mc = Minecraft.getInstance();
            if (mc.isSameThread()) {
                me.alpha432.oxevy.features.gui.WebClickGuiScreen.shutdownBrowser();
            } else {
                mc.execute(me.alpha432.oxevy.features.gui.WebClickGuiScreen::shutdownBrowser);
            }
            //?}
            if (contextConfigManager != null) contextConfigManager.saveActiveContextBeforeShutdown();
            configManager.save();
        }));

        checkHwidBan();

        long endTime = System.nanoTime();

        LOGGER.info("Initialized {} in {}ms",
                BuildConfig.NAME, (endTime - startTime) / 1000000.0);
    }

    //? if = 1.21.11 {
    private static void initMcef() {
        try {
            if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("mcef-modern")) {
                net.dimaskama.mcef.api.MCEFApi.initialize();
            }
        } catch (Throwable t) {
            LOGGER.warn("Could not start MCEF: {}", t.toString());
        }
    }
    //?}
    //? if < 1.21.11 || >= 26.3 {
    /*private static void initMcef() {
        // MCEF ships only on 1.21.11.
    }
    *///?}

    private static void checkHwidBan() {
        String hwid = HWID.get();
        LOGGER.info("Device HWID: {}", hwid);
        String nick = null;
        try {
            String profileNick = Minecraft.getInstance().getGameProfile().name();
            if (profileNick != null && !profileNick.isEmpty()) nick = profileNick;
        } catch (Exception ignored) {
        }
        final String finalNick = nick;
        modDataManager.checkBan(finalNick, hwid, bannedResult -> {
            LOGGER.info("HWID ban check result: nick={} banned={}", finalNick, bannedResult);
            if (!bannedResult) return;
            modDataManager.reportHwid(finalNick, hwid);
            applyBan();
        });
    }

    public static void applyBan() {
        if (banned) return;
        banned = true;
        LOGGER.warn("This copy of Oxevy is banned on this device (HWID). All modules locked.");
        try {
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                if (moduleManager != null) {
                    bannedEnabledModules.clear();
                    moduleManager.getModules().stream()
                            .filter(Feature::isEnabled)
                            .forEach(m -> bannedEnabledModules.add(m.getName()));
                    moduleManager.getModules().stream()
                            .filter(Feature::isEnabled)
                            .forEach(m -> m.disable());
                }
                //? if >= 26.3 {
                /*if (mc.gui.screen() == null || !(mc.gui.screen() instanceof BanScreen)) {
                    mc.gui.setScreen(new BanScreen());
                }
                *///?} else {
                if (mc.screen == null || !(mc.screen instanceof BanScreen)) {
                    mc.setScreen(new BanScreen());
                }
                //?}
            });
        } catch (Exception ignored) {
        }
    }

    public static void unban() {
        if (!banned) return;
        banned = false;
        LOGGER.info("HWID ban lifted. Restoring previous module state.");
        try {
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                if (moduleManager != null) {
                    for (String name : bannedEnabledModules) {
                        Module m = moduleManager.getModuleByName(name);
                        if (m != null && !m.isEnabled()) m.enable();
                    }
                }
                bannedEnabledModules.clear();
            });
        } catch (Exception ignored) {
        }
    }
}