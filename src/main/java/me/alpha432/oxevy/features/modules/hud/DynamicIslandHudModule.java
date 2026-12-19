package me.alpha432.oxevy.features.modules.hud;

//? if = 1.21.11 {
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
//?}
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.event.impl.input.MouseInputEvent;
import me.alpha432.oxevy.event.impl.render.Render2DEvent;
import me.alpha432.oxevy.event.system.Subscribe;
import me.alpha432.oxevy.features.settings.Setting;
import me.alpha432.oxevy.util.GuiCompat;
import me.alpha432.oxevy.util.ScreenUtil;
import me.alpha432.oxevy.util.render.RenderUtil;
//? if = 1.21.11 {
import me.alpha432.oxevy.web.ClickGuiWebBridge;
import net.dimaskama.mcef.api.MCEFApi;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.client.Minecraft;
//?}
//? if < 26.3 {
import net.minecraft.client.gui.GuiGraphics;
//?}
//? if = 1.21.11 {
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.BlitRenderState;
//?}
import net.minecraft.client.renderer.RenderPipelines;
//? if = 1.21.11 {
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import org.joml.Matrix3x2f;
//?}
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Pose;
import org.joml.Vector2f;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayDeque;
import java.util.Deque;

/*
 * Apple "Dynamic Island" style HUD widget.
 *
 * <p>The widget is a CEF browser whose texture is blitted into the Minecraft 2D GUI
 * render state. The browser must therefore be sized in <em>physical framebuffer
 * pixels</em> (the widget's GUI size multiplied by the GUI scale), because the
 * blit maps that texture onto {@code islandWidth x islandHeight} <em>GUI</em>
 * pixels. Sizing the browser in GUI pixels instead squeezes the whole page into
 * the widget box.
 *
 * <p>Sizing note: {@code Window#setGuiScale} derives
 * {@code guiScaledWidth = ceil(framebufferWidth / guiScale)}, so the authoritative
 * "physical pixels per GUI pixel" factor is {@link Window#getGuiScale()} - not
 * {@code framebufferWidth / guiScaledWidth}, which drifts by up to a pixel on
 * non-exact divisions. This matches how {@link HudModule#getMouseX()} maps mouse
 * input back into GUI space.
 *
 * <p>The CEF implementation above is retained for reference only; drawContent()
 * now renders a small native card instead.
 */
public class DynamicIslandHudModule extends HudModule {

    private static final String LOG_PREFIX = "[DynamicIsland] ";

    //? if = 1.21.11 {
    /** Fraction of full opacity the widget sits at when not hovered. */
    private static final float IDLE_ALPHA = 0.85f;
    /** Delay before a failed CEF init may be retried. */
    private static final long INIT_RETRY_DELAY_MS = 2000L;
    /** Give up (until the module is toggled) after this many failed attempts. */
    private static final int MAX_INIT_ATTEMPTS = 3;
    //?}

    /** Sentinel X: the island is horizontally centered on screen. */
    private static final float CENTERED_POSITION_X = -1.0f;
    private static final float DEFAULT_POS_X = CENTERED_POSITION_X;
    private static final float DEFAULT_POS_Y = 0.025f;

    /** Fixed widget size while a track is loaded (matches the web card design). */
    private static final float MUSIC_W = 278.0f;
    private static final float MUSIC_H = 138.0f;

    //? if = 1.21.11 {
    /** Time constant of the idle<->music size transition, in nanoseconds. */
    private static final double RESIZE_TAU_NS = 90.0e6;
    //?}

    //? if = 1.21.11 {
    private MCEFBrowser browser;
    private boolean browserInitialized = false;

    /** Currently applied (animated) widget size in GUI pixels. */
    private float curW = 216.0f;
    private float curH = 26.0f;
    /** Timestamp of the previous frame, for frame-rate independent smoothing. */
    private long lastFrameNs;

    /** Attempts consumed so far; reset on enable/disable. */
    private int initAttempts = 0;
    /** Earliest wall-clock time (ms) at which another init attempt may run. */
    private long nextInitAttemptAtMs = 0L;
    /** True once a chat message has been shown, so it is shown at most once. */
    private boolean reportedInitFailure = false;

    /**
     * Last size pushed to CEF, or -1 when the browser has never been sized.
     * {@code MCEFBrowser#resize} forwards to CEF's {@code wasResized()}, forcing a
     * full relayout + repaint, so it must only be called when the value really changed.
     */
    private int lastBrowserW = -1;
    private int lastBrowserH = -1;
    //?}

    private static final long MUSIC_SHOW_MS = 5000L;
    private long lastTrackChangeMs = 0L;
    private String lastTrackId = "";
    private boolean musicShowing = false;
    private long musicShowStartMs = 0L;
    /** True once the user clicked the island, keeping the music card open. */
    private volatile boolean musicPinned = false;

    // Settings. The seven booleans below are part of the config contract - keep
    // their exact names and types stable.
    public final Setting<Boolean> showFps = bool("Show FPS", true);
    public final Setting<Boolean> showPing = bool("Show Ping", false);
    public final Setting<Boolean> showMemory = bool("Show Memory", false);
    public final Setting<Boolean> showCoords = bool("Show Coordinates", true);
    public final Setting<Boolean> showTime = bool("Show Time", true);
    public final Setting<Boolean> showBiome = bool("Show Biome", false);
    public final Setting<Boolean> showDimension = bool("Show Dimension", false);

    public final Setting<Boolean> showLogo = bool("Show Logo", true);
    public final Setting<Boolean> showPose = bool("Show Pose", true);
    public final Setting<Boolean> showCps = bool("Show CPS", true);

    public final Setting<Float> islandWidth = num("Width", 216.0f, 150.0f, 400.0f);
    public final Setting<Float> islandHeight = num("Height", 26.0f, 18.0f, 60.0f);
    public final Setting<Float> opacity = num("Opacity", 1.0f, 0.1f, 1.0f);

    private final Deque<Long> leftClicks = new ArrayDeque<>();
    private final Deque<Long> rightClicks = new ArrayDeque<>();

    private static final Identifier OXEVY_LOGO =
            Identifier.fromNamespaceAndPath("oxevybundle", "mainmenu/oxevy_logo.png");
    private static final float UI_SCALE = 0.85f;
    private static final int CARD_W = 176;
    private static final int LOGO_W = 24;
    private static final int LOGO_H = 26;
    private static final int PAD = 6;
    private static final int TEXT_X = PAD + LOGO_W + 6;
    private static final int LINE_H = 10;

    public DynamicIslandHudModule() {
        super("DynamicIsland", "Apple Dynamic Island style native HUD widget", 216, 26);

        // Centered at the top; legacy saved positions are migrated on enable/render.
        pos.setValue(new Vector2f(DEFAULT_POS_X, DEFAULT_POS_Y));
    }

    private boolean hasLegacyDefaultPosition() {
        Vector2f current = pos.getValue();
        return Math.abs(current.x() - 0.1f) < 0.001f
                && (Math.abs(current.y() - 0.15f) < 0.001f || Math.abs(current.y() - 0.1f) < 0.001f);
    }

    private boolean usesCenteredAnchor() {
        return Float.compare(pos.getValue().x(), CENTERED_POSITION_X) == 0 || hasLegacyDefaultPosition();
    }

    private void applyPositionAndSizeMigration() {
        Vector2f currentPos = pos.getValue();
        boolean centeredAnchor = Float.compare(currentPos.x(), CENTERED_POSITION_X) == 0;
        boolean previousDefault = hasLegacyDefaultPosition();
        boolean invalidPosition = !centeredAnchor && !previousDefault
                && (currentPos.x() < 0.01f || currentPos.y() < 0.01f
                || currentPos.x() > 0.99f || currentPos.y() > 0.99f);
        if (previousDefault || invalidPosition) {
            pos.setValue(new Vector2f(DEFAULT_POS_X, DEFAULT_POS_Y));
            Oxevy.LOGGER.info(LOG_PREFIX + "Centered island at the top (migrated from {}, {})",
                    currentPos.x(), currentPos.y());
        }
        if (islandHeight.getValue() > 30.0f) {
            islandWidth.setValue(216.0f);
            islandHeight.setValue(26.0f);
            Oxevy.LOGGER.info(LOG_PREFIX + "Migrated island size to current default 216x26");
        }
    }

    @Override
    public float getX() {
        if (usesCenteredAnchor()) {
            return Math.max(0.0f, (mc.getWindow().getGuiScaledWidth() - getWidth()) / 2.0f);
        }
        return super.getX();
    }

    @Override
    public float getY() {
        if (hasLegacyDefaultPosition()) {
            return mc.getWindow().getGuiScaledHeight() * DEFAULT_POS_Y;
        }
        return super.getY();
    }

    @Override
    public float getWidth() {
        return super.getWidth();
    }

    @Override
    public float getHeight() {
        return super.getHeight();
    }

    @Override
    protected boolean showPanel() {
        return false;
    }

    @Override
    public void onEnable() {
        //? if = 1.21.11 {
        // Don't init here - wait until first render when world is loaded
        closeBrowser();
        initAttempts = 0;
        nextInitAttemptAtMs = 0L;
        reportedInitFailure = false;
        //?}

        musicPinned = false;
        applyPositionAndSizeMigration();

        // The island's now-playing view is fed by the MusicPlayer module's
        // system-media poller, which only runs while that module is enabled.
        // Users should not have to know about that dependency: enabling the
        // island starts (or restarts) the poller. The poller's standalone card
        // stays hidden unless the user turns "Show Card" on.
        try {
            MusicPlayerHudModule music = Oxevy.moduleManager.getModuleByClass(MusicPlayerHudModule.class);
            if (music != null) {
                boolean wasEnabled = music.isEnabled();
                if (!wasEnabled) music.enable();
                boolean started = music.ensurePollerRunning();
                if (!wasEnabled || started) {
                    Oxevy.LOGGER.info(LOG_PREFIX + "Started the MusicPlayer poller to feed the island");
                }
            }
        } catch (Throwable t) {
            Oxevy.LOGGER.debug(LOG_PREFIX + "Could not start the MusicPlayer poller", t);
        }
    }

    @Override
    public void onDisable() {
        //? if = 1.21.11 {
        closeBrowser();
        initAttempts = 0;
        nextInitAttemptAtMs = 0L;
        reportedInitFailure = false;
        //?}
        musicPinned = false;
    }

    //? if = 1.21.11 {
    private void closeBrowser() {
        if (browser != null) {
            try {
                browser.close();
            } catch (Throwable t) {
                Oxevy.LOGGER.debug(LOG_PREFIX + "Ignoring error while closing browser", t);
            }
            browser = null;
        }
        browserInitialized = false;
        lastBrowserW = -1;
        lastBrowserH = -1;
        lastTrackId = "";
        musicShowing = false;
        lastTrackChangeMs = System.currentTimeMillis();
    }

    /**
     * Lazily creates the browser on first draw (world is guaranteed loaded by then).
     * Retries are rate limited: at most one attempt every INIT_RETRY_DELAY_MS
     * and at most MAX_INIT_ATTEMPTS in total, so a permanently broken CEF
     * install cannot spam the log or hammer the browser process every frame.
     *
     * @return true if a browser is ready to be drawn
     */
    private boolean ensureBrowser() {
        if (browserInitialized && browser != null) return true;

        long now = System.currentTimeMillis();
        if (now < nextInitAttemptAtMs) return false;
        if (initAttempts >= MAX_INIT_ATTEMPTS) return false;

        initAttempts++;
        nextInitAttemptAtMs = now + INIT_RETRY_DELAY_MS;
        boolean firstAttempt = initAttempts == 1;

        try {
            MCEFApi.Initialization init = MCEFApi.initialize();
            if (init == null || !init.isDone()) {
                String stage = init == null ? "no initialization handle" : String.valueOf(init.getStage());
                logInitFailure(firstAttempt, "MCEF is not ready yet (" + stage + ")", null);
                return false;
            }

            // getInstance() may legitimately return null or throw if MCEF was never
            // loaded (it is an optional mod) - do not let that kill the render loop.
            MCEFApi api = MCEFApi.getInstance();
            if (api == null) {
                logInitFailure(firstAttempt, "MCEF API instance is unavailable", null);
                return false;
            }

            String url = ClickGuiWebBridge.ensureStarted() + "island/";
            browser = api.createBrowser(url, true);
            if (browser == null) {
                logInitFailure(firstAttempt, "MCEF returned a null browser", null);
                return false;
            }
            browser.setFocus(false);

            // Size immediately so the first blit is not of an unsized texture.
            lastBrowserW = -1;
            lastBrowserH = -1;
            syncBrowserSize(islandWidth.getValue(), islandHeight.getValue());

            browserInitialized = true;
            reportedInitFailure = false;
            Oxevy.LOGGER.info(LOG_PREFIX + "Browser created at {} ({}x{} physical)",
                    url, lastBrowserW, lastBrowserH);
            return true;
        } catch (Throwable t) {
            logInitFailure(firstAttempt, "Failed to init CEF: " + t, t);
            // Drop any half-built browser so we do not leak it across retries.
            closeBrowser();
            nextInitAttemptAtMs = System.currentTimeMillis() + INIT_RETRY_DELAY_MS;
            return false;
        }
    }

    /**
     * Logs an init failure once at WARN and thereafter at DEBUG, so a permanently
     * failing install produces one visible log line instead of one per frame.
     */
    private void logInitFailure(boolean firstAttempt, String message, Throwable t) {
        if (firstAttempt) {
            Oxevy.LOGGER.warn(LOG_PREFIX + message
                    + " (attempt 1/" + MAX_INIT_ATTEMPTS + "; retrying every "
                    + INIT_RETRY_DELAY_MS + "ms)", t);
        } else {
            Oxevy.LOGGER.debug(LOG_PREFIX + message
                    + " (attempt " + initAttempts + "/" + MAX_INIT_ATTEMPTS + ")", t);
        }

        if (initAttempts < MAX_INIT_ATTEMPTS || reportedInitFailure) return;
        reportedInitFailure = true;
        Oxevy.LOGGER.warn(LOG_PREFIX + "Giving up on CEF after " + MAX_INIT_ATTEMPTS + " attempts");

        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null) return;
            mc.execute(() -> {
                try {
                    var player = Minecraft.getInstance().player;
                    if (player != null) {
                        player.displayClientMessage(
                                Component.literal("Dynamic Island: CEF unavailable, widget disabled"), false);
                    }
                } catch (Throwable ignored) {
                    // Never let a chat message take down the render thread.
                }
            });
        } catch (Throwable ignored) {
            // Minecraft instance not ready - logging above is the only notification.
        }
    }

    /**
     * Pushes the widget's physical pixel size to CEF, but only when it differs from
     * the size CEF currently has. Resizing forces a full relayout + repaint, so
     * doing it every frame starves CEF and tanks performance.
     *
     * @param guiW widget width in GUI-scaled pixels
     * @param guiH widget height in GUI-scaled pixels
     */
    private void syncBrowserSize(float guiW, float guiH) {
        if (browser == null) return;

        Window window = Minecraft.getInstance().getWindow();
        if (window == null) return;
        int scale = Math.max(1, window.getGuiScale());

        int physicalW = Math.max(1, (int) Math.ceil((double) guiW * scale));
        int physicalH = Math.max(1, (int) Math.ceil((double) guiH * scale));

        if (physicalW == lastBrowserW && physicalH == lastBrowserH) return;

        // Record before resizing: a throwing resize must not turn into a per-frame retry.
        lastBrowserW = physicalW;
        lastBrowserH = physicalH;
        try {
            browser.resize(physicalW, physicalH);
            Oxevy.LOGGER.debug(LOG_PREFIX + "Resized browser to {}x{} physical", physicalW, physicalH);
        } catch (Throwable t) {
            Oxevy.LOGGER.debug(LOG_PREFIX + "Browser resize failed", t);
        }
    }
    //?}

    /** True while the music card is open, either briefly or after a click. */
    public boolean isMusicExpanded() {
        return musicPinned || (musicShowing && System.currentTimeMillis() - musicShowStartMs < MUSIC_SHOW_MS);
    }

    @Subscribe(priority = 100)
    public void onIslandClick(MouseInputEvent event) {
        if (event.getButton() != 0 || event.getAction() != 1 || ScreenUtil.isOpen() || nullCheck()) return;

        int mouseX = getMouseX();
        int mouseY = getMouseY();
        float x = getX();
        float y = getY();
        if (mouseX < x || mouseX >= x + getWidth() || mouseY < y || mouseY >= y + getHeight()) return;

        MusicPlayerHudModule music = Oxevy.moduleManager == null ? null
                : Oxevy.moduleManager.getModuleByClass(MusicPlayerHudModule.class);
        MusicPlayerHudModule.NowPlaying np = music == null ? null : music.nowPlaying();
        if (np == null || !np.available || !np.hasTrack) return;

        musicPinned = !musicPinned;
        if (!musicPinned) musicShowing = false;
        event.cancel();
        playEnableSound();
    }

    private boolean shouldShowMusic() {
        try {
            MusicPlayerHudModule music = Oxevy.moduleManager.getModuleByClass(MusicPlayerHudModule.class);
            if (music == null) return false;
            MusicPlayerHudModule.NowPlaying np = music.nowPlaying();
            if (np == null || !np.available || !np.hasTrack) {
                musicShowing = false;
                musicPinned = false;
                return false;
            }
            String trackId = (np.artist == null ? "" : np.artist) + "|" + (np.title == null ? "" : np.title);
            long now = System.currentTimeMillis();
            if (!trackId.equals(lastTrackId) && !trackId.isEmpty() && !(np.title == null || np.title.isEmpty())) {
                lastTrackId = trackId;
                lastTrackChangeMs = now;
                musicShowing = true;
                musicShowStartMs = now;
                return true;
            }
            if (musicPinned) return true;
            if (musicShowing && now - musicShowStartMs < MUSIC_SHOW_MS) {
                return true;
            }
            musicShowing = false;
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Counts clicks in the last second so the island can show CPS. */
    @Subscribe(priority = 200)
    public void onCps(MouseInputEvent e) {
        if (e.getAction() != 1) return;
        long now = System.currentTimeMillis();
        if (e.getButton() == InputConstants.MOUSE_BUTTON_LEFT) {
            leftClicks.addLast(now);
        } else if (e.getButton() == InputConstants.MOUSE_BUTTON_RIGHT) {
            rightClicks.addLast(now);
        }
    }

    private static int cps(Deque<Long> clicks, long cutoff) {
        while (!clicks.isEmpty() && clicks.peekFirst() < cutoff) {
            clicks.pollFirst();
        }
        return clicks.size();
    }

    private static String stripNamespace(String id) {
        int colon = id.indexOf(':');
        return colon >= 0 ? id.substring(colon + 1) : id;
    }

    //? if = 1.21.11 {
    /**
     * Animates curW/curH toward the target size (music card or configured pill)
     * with frame-rate independent exponential smoothing, then applies the result
     * to the module hit box. Returns the animated size.
     */
    private float[] animateSize(float targetW, float targetH) {
        long now = System.nanoTime();
        long dt = lastFrameNs == 0L ? 0L : now - lastFrameNs;
        lastFrameNs = now;
        double alpha = 1.0 - Math.exp(-dt / RESIZE_TAU_NS);
        curW += (targetW - curW) * (float) alpha;
        curH += (targetH - curH) * (float) alpha;
        if (Math.abs(targetW - curW) < 0.5f) curW = targetW;
        if (Math.abs(targetH - curH) < 0.5f) curH = targetH;
        setWidth(curW);
        setHeight(curH);
        return new float[]{curW, curH};
    }
    //?}

    @Override
    public void drawContent(Render2DEvent e) {
        if (nullCheck()) return;
        applyPositionAndSizeMigration();

        // Keep the music state fresh for isMusicExpanded(); the native card
        // itself does not render the track title.
        shouldShowMusic();

        int lines = 0;
        if (showPose.getValue()) lines++;
        if (showDimension.getValue()) lines++;
        if (showCoords.getValue()) lines++;
        if (showFps.getValue()) lines++;
        if (showCps.getValue()) lines++;
        if (showPing.getValue()) lines++;
        if (showBiome.getValue()) lines++;

        int h = PAD * 2 + Math.max(LOGO_H, lines * LINE_H);
        float drawW = CARD_W * UI_SCALE;
        float drawH = h * UI_SCALE;

        var ctx = e.getContext();
        float x = getX();
        float y = getY();

        ctx.pose().pushMatrix();
        try {
            ctx.pose().translate(x, y);
            ctx.pose().scale(UI_SCALE, UI_SCALE);

            RenderUtil.outlinedRoundRect(ctx, 0.0f, 0.0f, CARD_W, h, 8.0f, 0xAA0D0D0D, 0x55FFFFFF);

            int textY = PAD;
            if (showLogo.getValue()) {
                ctx.blit(RenderPipelines.GUI_TEXTURED, OXEVY_LOGO,
                        PAD, PAD, 272.0f, 170.0f, LOGO_W, LOGO_H, 476, 519, 1024, 1024);
            }
            if (showPose.getValue()) {
                Pose pose = mc.player.getPose();
                GuiCompat.text(ctx, mc.font, "§7Pose: §f" + pose.getSerializedName(), TEXT_X, textY, 0xFFFFFFFF);
                textY += LINE_H;
            }
            if (showDimension.getValue()) {
                GuiCompat.text(ctx, mc.font,
                        "§7Dim: §f" + stripNamespace(mc.level.dimension().identifier().toString()),
                        TEXT_X, textY, 0xFFFFFFFF);
                textY += LINE_H;
            }
            if (showCoords.getValue()) {
                var bp = mc.player.blockPosition();
                GuiCompat.text(ctx, mc.font, "§7XYZ: §f" + bp.getX() + " " + bp.getY() + " " + bp.getZ(),
                        TEXT_X, textY, 0xFFFFFFFF);
                textY += LINE_H;
            }
            if (showFps.getValue()) {
                int fps = mc.getFps();
                String color = fps >= 60 ? "§a" : fps >= 30 ? "§e" : "§c";
                GuiCompat.text(ctx, mc.font, "§7FPS: " + color + fps, TEXT_X, textY, 0xFFFFFFFF);
                textY += LINE_H;
            }
            if (showCps.getValue()) {
                long cutoff = System.currentTimeMillis() - 1000L;
                GuiCompat.text(ctx, mc.font, "§7CPS: §f" + cps(leftClicks, cutoff) + "/" + cps(rightClicks, cutoff),
                        TEXT_X, textY, 0xFFFFFFFF);
                textY += LINE_H;
            }
            if (showPing.getValue()) {
                int ping = -1;
                try {
                    var conn = mc.getConnection();
                    if (conn != null) {
                        var info = conn.getPlayerInfo(mc.player.getUUID());
                        if (info != null) ping = info.getLatency();
                    }
                } catch (Throwable ignored) {
                    // No connection (singleplayer) - show a dash.
                }
                GuiCompat.text(ctx, mc.font, "§7Ping: §f" + (ping < 0 ? "--" : ping + "ms"),
                        TEXT_X, textY, 0xFFFFFFFF);
                textY += LINE_H;
            }
            if (showBiome.getValue()) {
                String biome = mc.level.getBiome(mc.player.blockPosition())
                        .unwrapKey()
                        .map(k -> k.identifier().toString())
                        .map(DynamicIslandHudModule::stripNamespace)
                        .orElse("unknown");
                GuiCompat.text(ctx, mc.font, "§7Biome: §f" + biome, TEXT_X, textY, 0xFFFFFFFF);
            }
        } finally {
            ctx.pose().popMatrix();
        }

        setWidth(drawW);
        setHeight(drawH);

    }

    //? if = 1.21.11 {
    /**
     * CEF blit path, retained for reference: the island now renders as a native
     * card in {@link #drawContent(Render2DEvent)}. Kept as real code so it stays
     * compilable on the version that ships MCEF.
     */
    @SuppressWarnings("unused")
    private void drawBrowserLayer(Render2DEvent e, float w, float h) {
        if (!ensureBrowser()) return;

        // Track the widget size (and any GUI-scale / window change) every frame.
        // syncBrowserSize is a no-op unless the value actually changed.
        syncBrowserSize(w, h);

        GpuTextureView view;
        try {
            view = browser.getTextureView();
        } catch (Throwable t) {
            Oxevy.LOGGER.debug(LOG_PREFIX + "getTextureView() failed", t);
            return;
        }
        if (view == null) {
            // Normal for the first few frames after creation; not worth logging.
            return;
        }

        var ctx = e.getContext();
        float x = getX();
        float y = getY();
        int x0 = (int) x;
        int y0 = (int) y;
        int x1 = (int) (x + w);
        int y1 = (int) (y + h);
        // ScreenRectangle(int, int, int, int) is (x, y, width, height) - its
        // accessors are right() == x + width and bottom() == y + height.
        int scissorW = Math.max(1, x1 - x0);
        int scissorH = Math.max(1, y1 - y0);

        // Single animation source: the base class already drives hoverAnim toward
        // 1.0 on hover / 0.0 off hover, and updateAnimations() runs immediately
        // before drawContent(). Using it avoids the two-value tug-of-war that made
        // the island flicker.
        float alpha = opacity.getValue() * (IDLE_ALPHA + (1.0f - IDLE_ALPHA) * hoverAnim);
        int alphaByte = Math.max(0, Math.min(255, (int) (alpha * 255.0f)));
        int color = ARGB.color(alphaByte, 255, 255, 255);

        ctx.pose().pushMatrix();
        try {
            ctx.guiRenderState.submitGuiElement(new BlitRenderState(
                    RenderPipelines.GUI_TEXTURED,
                    TextureSetup.singleTexture(
                            view,
                            RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
                    ),
                    new Matrix3x2f(ctx.pose()),
                    x0, y0, x1, y1,
                    0.0F, 1.0F, 0.0F, 1.0F,
                    color,
                    // Scissor is in GUI-scaled screen space, so it has to be the
                    // widget's real on-screen rect - not (0, 0, w, h), which clips
                    // everything outside the top-left corner of the screen.
                    new ScreenRectangle(x0, y0, scissorW, scissorH)
            ));
        } finally {
            ctx.pose().popMatrix();
        }
    }
    //?}
}
