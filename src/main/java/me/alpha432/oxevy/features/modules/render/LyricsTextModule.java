/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  com.google.gson.JsonParser
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.Entity$RemovalReason
 *  net.minecraft.world.entity.EntityType
 *  net.minecraft.world.level.Level
 *  net.minecraft.network.chat.Component
 *  com.mojang.math.Transformation
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.world.entity.Display$BillboardConstraints
 *  net.minecraft.world.entity.Display$TextDisplay
 *  org.joml.Quaternionf
 *  org.joml.Quaternionfc
 *  org.joml.Vector3f
 *  org.joml.Vector3fc
 */
package me.alpha432.oxevy.features.modules.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
//? if >= 26.3 {
/*import java.lang.reflect.Method;
*///?}
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.modules.hud.MusicPlayerHudModule;
import me.alpha432.oxevy.features.settings.Setting;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
//? if >= 26.3 {
/*import net.minecraft.world.entity.EntityTypes;
*///?} else {
import net.minecraft.world.entity.EntityType;
//?}
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import com.mojang.math.Transformation;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class LyricsTextModule
extends Module {
    public final Setting<Double> radius = this.num("Radius", 8.0, 2.0, 32.0);
    public final Setting<Boolean> showTitle = this.bool("ShowTitle", true);
    private static final double RESPAWN_DIST_SQR = 2304.0;
    private static final int MAX_LINES = 300;
    private static final float TEXT_SCALE = 3.0f;
    private static final long FETCH_RETRY_MS = 15_000L;
    private static final String LRCLIB_SEARCH = "https://lrclib.net/api/search?artist_name=%s&track_name=%s";
    private static final Pattern TIME_TAG = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
    private volatile List<TimedLine> fetchedLines = List.of();
    private volatile String fetchedKey = "";
    private volatile boolean fetching;
    private volatile String failedKey = "";
    private volatile long retryAfterMs;
    private Display.TextDisplay lineText;
    private Display.TextDisplay titleText;
    private boolean pollerBootstrapped;
    private String activeKey = "";
    private int lastIdx = -2;
    private String lastShown = "";
    private String shownTitle;
    private final Random random = new Random();
    //? if >= 26.3 {
    /*private static final java.util.concurrent.atomic.AtomicInteger NEXT_TEXT_ID =
        new java.util.concurrent.atomic.AtomicInteger(2_000_000_000);
    *///?}
    private double anchorX;
    private double anchorY;
    private double anchorZ;

    public LyricsTextModule() {
        super("Lyrics", "Synced 3D lyrics of the current track, hopping line by line", Module.Category.RENDER);
    }

    @Override
    public void onEnable() {
        this.ensureMusicPoller();
    }

    /** Module.enable() skips onEnable() on the main menu, so retry once in-world. */
    private void ensureMusicPoller() {
        if (this.pollerBootstrapped) return;
        try {
            MusicPlayerHudModule music = Oxevy.moduleManager == null ? null
                    : Oxevy.moduleManager.getModuleByClass(MusicPlayerHudModule.class);
            if (music != null) {
                if (!music.isEnabled()) music.enable();
                music.ensurePollerRunning();
            }
            this.pollerBootstrapped = true;
        } catch (Throwable t) {
            Oxevy.LOGGER.debug("[Lyrics] Could not start the MusicPlayer poller", t);
        }
    }

    @Override
    public void onDisable() {
        this.remove(this.lineText);
        this.remove(this.titleText);
        this.lineText = null;
        this.titleText = null;
        this.resetSync();
    }

    @Override
    public void onTick() {
        String title;
        this.ensureMusicPoller();
        if (LyricsTextModule.mc.player == null || LyricsTextModule.mc.level == null) {
            return;
        }
        if (this.lineText != null && this.lineText.level() != LyricsTextModule.mc.level) {
            this.lineText = null;
            this.titleText = null;
            this.resetSync();
        }
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        String key = LyricsTextModule.trackKey(np);
        this.maybeFetch(key, np);
        if (!key.equals(this.activeKey)) {
            this.resetSync();
            this.activeKey = key;
        }
        if (this.lineText == null) {
            this.lineText = this.createText();
        }
        String string = title = this.showTitle.getValue() != false && np != null && np.hasTrack ? LyricsTextModule.titleLine(np) : null;
        if (title == null) {
            this.remove(this.titleText);
            this.titleText = null;
        } else {
            if (this.titleText == null) {
                this.titleText = this.createText();
            }
            if (!title.equals(this.shownTitle)) {
                //? if >= 26.3 {
                /*this.titleText.setText(Component.literal(title));
                *///?} else {
                this.titleText.setText(Component.literal(title));
                //?}
                this.shownTitle = title;
            }
        }
        List<TimedLine> timed = key.equals(this.fetchedKey) ? this.fetchedLines : List.of();
        long posUs = np == null ? 0L : Math.max(0L, np.positionUs);
        int idx = LyricsTextModule.lineIndex(timed, posUs);
        if (idx != this.lastIdx) {
            this.lastIdx = idx;
            this.moveRandom(this.lineText);
        }
        String shown = LyricsTextModule.shownLine(timed, idx, posUs);
        if (shown.isEmpty() && timed.isEmpty() && np != null && np.hasTrack) {
            shown = "\u266a";
        }
        if (!shown.equals(this.lastShown)) {
            //? if >= 26.3 {
            /*this.lineText.setText(Component.literal(shown));
            *///?} else {
            this.lineText.setText(Component.literal(shown));
            //?}
            this.lastShown = shown;
        }
        // Rotation is locked at spawn; only re-anchor when the player walks away.
        if (LyricsTextModule.mc.player.distanceToSqr(this.anchorX, this.anchorY, this.anchorZ) > 2304.0) {
            this.moveRandom(this.lineText);
            if (this.titleText != null) {
                this.moveRandom(this.titleText);
            }
        }
    }

    private void resetSync() {
        this.activeKey = "";
        this.lastIdx = -2;
        this.lastShown = "";
        this.shownTitle = null;
    }

    private Display.TextDisplay createText() {
        //? if >= 26.3 {
        /*Display.TextDisplay text = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, LyricsTextModule.mc.level);
        text.setId(NEXT_TEXT_ID.getAndIncrement());
        *///?} else {
        Display.TextDisplay text = new Display.TextDisplay(EntityType.TEXT_DISPLAY, LyricsTextModule.mc.level);
        //?}
        //? if >= 26.3 {
        /*text.setBillboardConstraints(Display.BillboardConstraints.FIXED);
        text.setNoGravity(true);
        text.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(3.0f, 3.0f, 3.0f), new Quaternionf()));
        text.setBackgroundColor(0x40000000);
        text.setFlags((byte)(text.getFlags() | Display.TextDisplay.FLAG_SHADOW));
        text.setViewRange(2.0f);
        *///?} else {
        text.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        text.setNoGravity(true);
        text.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(3.0f, 3.0f, 3.0f), new Quaternionf()));
        text.setBackgroundColor(0x40000000);
        text.setFlags((byte)(text.getFlags() | Display.TextDisplay.FLAG_SHADOW));
        text.setViewRange(2.0f);
        //?}
        this.moveRandom(text);
        LyricsTextModule.mc.level.addEntity(text);
        return text;
    }

    /**
     * Spawns the text at a random point inside the player's FOV and locks its rotation to the
     * look direction at that moment. shortcut: TextDisplay uses the Minecraft font — a Lyrics3D-style
     * MSDF font (Inter-like) needs a custom world text renderer; upgrade if the font matters.
     */
    private void moveRandom(Display.TextDisplay text) {
        this.random.setSeed(System.nanoTime());
        double dist = 2.0 + this.random.nextDouble() * (Math.max(2.0, this.radius.getValue()) - 2.0);
        float fov = LyricsTextModule.mc.options.fov().get().floatValue();
        double yaw = Math.toRadians(LyricsTextModule.mc.player.getYRot())
            + Math.toRadians((this.random.nextDouble() * 2.0 - 1.0) * fov / 2.0);
        double pitch = Math.toRadians(LyricsTextModule.mc.player.getXRot())
            + Math.toRadians((this.random.nextDouble() * 2.0 - 1.0) * fov / 2.0);
        double dx = -Math.sin(yaw) * Math.cos(pitch);
        double dy = -Math.sin(pitch);
        double dz = Math.cos(yaw) * Math.cos(pitch);
        double x = LyricsTextModule.mc.player.getX() + dx * dist;
        double y = LyricsTextModule.mc.player.getEyeY() + dy * dist;
        double z = LyricsTextModule.mc.player.getZ() + dz * dist;
        text.setPos(x, y, z);
        // Lock the spawn-time look: fixed billboard, facing back toward the eye.
        text.setYRot((float)(-LyricsTextModule.mc.player.getYRot()));
        text.setXRot((float)(-LyricsTextModule.mc.player.getXRot()));
        this.anchorX = LyricsTextModule.mc.player.getX();
        this.anchorY = LyricsTextModule.mc.player.getY();
        this.anchorZ = LyricsTextModule.mc.player.getZ();
    }

    private void remove(Display.TextDisplay text) {
        if (text == null) {
            return;
        }
        text.discard();
    }

    private void maybeFetch(String key, MusicPlayerHudModule.NowPlaying np) {
        if (np == null || !np.hasTrack || this.fetching || key.equals(this.fetchedKey)
                || (key.equals(this.failedKey) && System.currentTimeMillis() < this.retryAfterMs)) {
            return;
        }
        String artist = np.artist;
        String title = np.title;
        this.fetching = true;
        Thread fetcher = new Thread(() -> {
            List<TimedLine> result = List.of();
            try {
                result = this.fetchTimedLyrics(artist, title);
            }
            catch (Exception exception) {
                Oxevy.LOGGER.warn("[Lyrics] Could not fetch lyrics for {} - {}", artist, title, exception);
            }
            finally {
                if (result.isEmpty()) {
                    this.failedKey = key;
                    this.retryAfterMs = System.currentTimeMillis() + FETCH_RETRY_MS;
                } else {
                    this.fetchedLines = result;
                    this.fetchedKey = key;
                    this.failedKey = "";
                    this.retryAfterMs = 0L;
                }
                this.fetching = false;
            }
        }, "Lyrics-Fetcher");
        fetcher.setDaemon(true);
        fetcher.start();
    }

    private List<TimedLine> fetchTimedLyrics(String artist, String title) throws Exception {
        String body;
        String url = String.format(Locale.ROOT, LRCLIB_SEARCH, URLEncoder.encode(artist, StandardCharsets.UTF_8), URLEncoder.encode(title, StandardCharsets.UTF_8));
        URLConnection conn = new URL(url).openConnection();
        conn.setRequestProperty("User-Agent", "Mozilla/5.0");
        conn.setConnectTimeout(4000);
        conn.setReadTimeout(4000);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));){
            body = reader.lines().collect(Collectors.joining("\n"));
        }
        JsonArray hits = JsonParser.parseString(body).getAsJsonArray();
        if (hits.isEmpty()) {
            return List.of();
        }
        for (JsonElement element : hits) {
            List<TimedLine> parsed;
            JsonObject hit;
            String synced;
            if (!element.isJsonObject() || (synced = LyricsTextModule.jsonText(hit = element.getAsJsonObject(), "syncedLyrics")) == null || synced.isBlank() || (parsed = LyricsTextModule.parseLrc(synced)).isEmpty()) continue;
            return parsed;
        }
        return List.of();
    }

    private static List<TimedLine> parseLrc(String raw) {
        ArrayList<TimedLine> out = new ArrayList<TimedLine>();
        for (String line : raw.split("\\R")) {
            Matcher tags = TIME_TAG.matcher(line);
            ArrayList<Long> stamps = new ArrayList<Long>();
            int after = 0;
            while (tags.find(after) && tags.start() == after) {
                stamps.add(LyricsTextModule.stampUs(tags));
                after = tags.end();
            }
            if (stamps.isEmpty()) continue;
            String rest = line.substring(after);
            ArrayList<TimedWord> words = new ArrayList<TimedWord>();
            Matcher inline = TIME_TAG.matcher(rest);
            int segStart = 0;
            long wordUs = stamps.get(0);
            while (inline.find()) {
                words.add(new TimedWord(wordUs, rest.substring(segStart, inline.start())));
                wordUs = LyricsTextModule.stampUs(inline);
                segStart = inline.end();
            }
            if (segStart > 0) {
                words.add(new TimedWord(wordUs, rest.substring(segStart)));
            }
            String text = rest.isBlank() ? "\u266a" : rest.trim();
            Iterator<Long> iterator = stamps.iterator();
            while (iterator.hasNext()) {
                long stamp = iterator.next();
                out.add(new TimedLine(stamp, text, words));
            }
            if (out.size() >= 300) break;
        }
        out.sort(Comparator.comparingLong(TimedLine::us));
        return out;
    }

    private static long stampUs(Matcher m) {
        long minutes = Long.parseLong(m.group(1));
        long seconds = Long.parseLong(m.group(2));
        long us = (minutes * 60L + seconds) * 1000000L;
        String fraction = m.group(3);
        if (fraction != null) {
            us = fraction.length() == 3 ? (us += Long.parseLong(fraction) * 1000L) : (us += Long.parseLong(fraction) * 10000L);
        }
        return us;
    }

    private static String jsonText(JsonObject obj, String member) {
        JsonElement element = obj.get(member);
        return element == null || element.isJsonNull() ? null : element.getAsString();
    }

    private MusicPlayerHudModule.NowPlaying nowPlaying() {
        MusicPlayerHudModule music;
        MusicPlayerHudModule musicPlayerHudModule = music = Oxevy.moduleManager == null ? null : Oxevy.moduleManager.getModuleByClass(MusicPlayerHudModule.class);
        if (music == null) {
            return null;
        }
        return music.nowPlaying();
    }

    private static String titleLine(MusicPlayerHudModule.NowPlaying np) {
        String line = "\u266a " + np.title;
        if (np.artist != null && !np.artist.isEmpty()) {
            line = line + " \u2014 " + np.artist;
        }
        return line;
    }

    private static String trackKey(MusicPlayerHudModule.NowPlaying np) {
        if (np == null || !np.hasTrack) {
            return "";
        }
        return (np.artist == null ? "" : np.artist) + "\u00a7" + (np.title == null ? "" : np.title);
    }

    private static int lineIndex(List<TimedLine> timed, long posUs) {
        int idx = -1;
        for (int i = 0; i < timed.size(); i++) {
            if (timed.get(i).us() > posUs) break;
            idx = i;
        }
        return idx;
    }

    private static String shownLine(List<TimedLine> timed, int idx, long posUs) {
        if (idx < 0) {
            return "";
        }
        TimedLine line = timed.get(idx);
        if (line.words().isEmpty()) {
            return line.text();
        }
        StringBuilder sb = new StringBuilder();
        for (TimedWord word : line.words()) {
            if (word.us() > posUs) continue;
            sb.append(word.text());
        }
        return TIME_TAG.matcher(sb).replaceAll("");
    }

    // ── OneConfig HUD snapshot API (no mc / lastShown dependency) ──

    public String hudTitle() {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        return np == null || !np.hasTrack ? "" : LyricsTextModule.titleLine(np);
    }

    public String hudCurrentLine() {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        String key = LyricsTextModule.trackKey(np);
        if (np == null || !np.hasTrack || !key.equals(this.fetchedKey)) {
            return "";
        }
        List<TimedLine> timed = this.fetchedLines;
        long posUs = Math.max(0L, np.positionUs);
        return LyricsTextModule.shownLine(timed, LyricsTextModule.lineIndex(timed, posUs), posUs);
    }

    public boolean hudHasLyrics() {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        String key = LyricsTextModule.trackKey(np);
        return !key.isEmpty() && key.equals(this.fetchedKey) && !this.fetchedLines.isEmpty();
    }

    /** The line [offset] lines from the current one (cleaned), or "" when absent. */
    public String hudNeighborLine(int offset) {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        String key = LyricsTextModule.trackKey(np);
        if (np == null || !np.hasTrack || !key.equals(this.fetchedKey)) {
            return "";
        }
        int idx = LyricsTextModule.lineIndex(this.fetchedLines, Math.max(0L, np.positionUs)) + offset;
        if (idx < 0 || idx >= this.fetchedLines.size()) {
            return "";
        }
        return TIME_TAG.matcher(this.fetchedLines.get(idx).text()).replaceAll("").trim();
    }

    public String hudArtist() {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        return np == null ? "" : np.artist;
    }

    public String hudPositionText() {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        return np == null ? "0:00" : MusicPlayerHudModule.bridgeTimeForHud(np.positionUs / 1_000_000L);
    }

    public String hudLengthText() {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        return np == null ? "0:00" : MusicPlayerHudModule.bridgeTimeForHud(np.lengthUs / 1_000_000L);
    }

    public float hudSongProgress() {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        if (np == null || np.lengthUs <= 0L) return 0f;
        return Math.max(0f, Math.min(1f, np.positionUs / (float) np.lengthUs));
    }

    public String hudStatus() {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        if (np == null || !np.hasTrack) {
            return "No track";
        }
        String key = LyricsTextModule.trackKey(np);
        if (key.equals(this.fetchedKey) && !this.fetchedLines.isEmpty()) {
            String line = this.hudCurrentLine();
            return line.isEmpty() ? "\u266a" : line;
        }
        if (this.fetching || !key.equals(this.failedKey) || System.currentTimeMillis() >= this.retryAfterMs) {
            return "Loading\u2026";
        }
        return "No synced lyrics";
    }

    /** The full current line (all words), not the time-filtered one. */
    public String hudFullLine() {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        String key = LyricsTextModule.trackKey(np);
        if (np == null || !np.hasTrack || !key.equals(this.fetchedKey)) {
            return "";
        }
        int idx = LyricsTextModule.lineIndex(this.fetchedLines, Math.max(0L, np.positionUs));
        if (idx < 0) {
            return "";
        }
        return TIME_TAG.matcher(this.fetchedLines.get(idx).text()).replaceAll("").trim();
    }

    /** 0-based index of the word the playback is on within hudFullLine(); -1 when unavailable. */
    public int hudCurrentWordIndex() {
        MusicPlayerHudModule.NowPlaying np = this.nowPlaying();
        String key = LyricsTextModule.trackKey(np);
        if (np == null || !np.hasTrack || !key.equals(this.fetchedKey)) {
            return -1;
        }
        List<TimedLine> timed = this.fetchedLines;
        long posUs = Math.max(0L, np.positionUs);
        int idx = LyricsTextModule.lineIndex(timed, posUs);
        if (idx < 0) {
            return -1;
        }
        TimedLine line = timed.get(idx);
        String full = this.hudFullLine();
        String[] words = full.split(" +");
        if (words.length == 0) {
            return -1;
        }
        if (!line.words().isEmpty()) {
            StringBuilder started = new StringBuilder();
            for (TimedWord word : line.words()) {
                if (word.us() > posUs) break;
                started.append(word.text());
            }
            int seen = 0;
            for (String token : started.toString().split(" +")) {
                if (!token.isBlank()) ++seen;
            }
            return Math.min(Math.max(0, seen - 1), words.length - 1);
        }
        long endUs = idx + 1 < timed.size() ? timed.get(idx + 1).us() : line.us() + 4_000_000L;
        float progress = (float) (posUs - line.us()) / Math.max(1_000_000L, endUs - line.us());
        return Math.min(words.length - 1, (int) (progress * words.length));
    }

    private record TimedLine(long us, String text, List<TimedWord> words) {
    }

    private record TimedWord(long us, String text) {
    }
}
