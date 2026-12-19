package me.alpha432.oxevy.manager;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Per-server / per-singleplayer-world module settings, overlaid on top of a
 * named global profile. Bindings live in {@code oxevy/context-configs/bindings.json};
 * per-context overrides in {@code oxevy/context-configs/modules/<key>.json}.
 */
public final class ContextConfigManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("ContextConfigManager");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final ConfigManager configManager;
    private final ModuleManager moduleManager;
    private final Path directory;
    private final Path bindingsFile;
    private final Path modulesDirectory;
    private final Map<String, String> bindings = new HashMap<>();

    private JsonObject baselineModules;
    private String baselineProfile = "default";
    private String activeContextKey;
    private String activeContextLabel;

    public ContextConfigManager(ConfigManager configManager, ModuleManager moduleManager) {
        this.configManager = Objects.requireNonNull(configManager, "configManager");
        this.moduleManager = Objects.requireNonNull(moduleManager, "moduleManager");
        Path base = configManager.getConfigFolder();
        this.directory = base.resolve("context-configs");
        this.bindingsFile = this.directory.resolve("bindings.json");
        this.modulesDirectory = this.directory.resolve("modules");
        this.loadBindings();
        this.captureGlobalBaseline();
    }

    public synchronized void captureGlobalBaseline() {
        this.baselineProfile = this.configManager.getCurrentConfig();
        JsonElement modules = this.moduleManager.toJson();
        this.baselineModules = modules != null && modules.isJsonObject()
                ? modules.getAsJsonObject().deepCopy() : null;
    }

    public synchronized void onWorldJoin() {
        if (this.activeContextKey != null) {
            this.finishActiveContext();
        }
        this.captureGlobalBaseline();
        ContextRef context = this.resolveCurrentContext();
        if (context == null) {
            return;
        }
        this.activeContextKey = context.key();
        this.activeContextLabel = context.label();
        String profileName = this.bindings.get(this.activeContextKey);
        if (profileName == null) {
            return;
        }
        JsonObject profileModules = this.readProfileModules(profileName);
        if (profileModules == null) {
            LOGGER.warn("Context '{}' refers to missing config profile '{}'; ignoring the binding",
                    this.activeContextLabel, profileName);
            this.bindings.remove(this.activeContextKey);
            this.saveBindings();
            return;
        }
        JsonObject merged = this.baselineModules == null
                ? new JsonObject() : this.baselineModules.deepCopy();
        mergeModuleSettings(merged, profileModules);
        JsonObject contextModules = this.readContextModules(this.activeContextKey);
        if (contextModules != null) {
            mergeModuleSettings(merged, contextModules);
        }
        this.configManager.setContextProfileActive(true);
        this.moduleManager.fromJson(merged);
        LOGGER.info("Applied config '{}' for {}", profileName, this.activeContextLabel);
    }

    public synchronized void onWorldDisconnect() {
        this.finishActiveContext();
    }

    public synchronized void saveActiveContextBeforeShutdown() {
        this.saveActiveContextModules();
    }

    public synchronized boolean isContextActive() {
        return this.activeContextKey != null;
    }

    public synchronized boolean isCurrentContextBound() {
        return this.activeContextKey != null && this.bindings.containsKey(this.activeContextKey);
    }

    public synchronized String getCurrentContextLabel() {
        return this.activeContextLabel;
    }

    public synchronized String getContextStatus() {
        if (this.activeContextKey == null) {
            return "No active server/world";
        }
        String profile = this.bindings.get(this.activeContextKey);
        String label = this.activeContextLabel == null ? "Unknown context" : this.activeContextLabel;
        return profile == null ? label + " (global config)" : label + " \u2192 " + profile;
    }

    public synchronized String getBoundProfileName() {
        return this.activeContextKey == null ? null : this.bindings.get(this.activeContextKey);
    }

    public synchronized boolean bindCurrentContextToProfile(String requestedName) {
        if (this.activeContextKey == null) {
            this.onWorldJoin();
        }
        if (this.activeContextKey == null || requestedName == null) {
            return false;
        }
        String profileName = requestedName.trim().toLowerCase(Locale.ROOT);
        if (!ConfigManager.isValidName(profileName) || !this.configManager.listConfigs().contains(profileName)) {
            return false;
        }
        JsonObject profileModules = this.readProfileModules(profileName);
        if (profileModules == null) {
            return false;
        }
        this.bindings.put(this.activeContextKey, profileName);
        this.saveBindings();
        this.writeContextModules(this.activeContextKey, profileModules);
        JsonElement current = this.moduleManager.toJson();
        JsonObject merged = this.baselineModules == null
                ? (current != null && current.isJsonObject() ? current.getAsJsonObject().deepCopy() : new JsonObject())
                : this.baselineModules.deepCopy();
        mergeModuleSettings(merged, profileModules);
        this.configManager.setContextProfileActive(true);
        this.moduleManager.fromJson(merged);
        LOGGER.info("Bound config '{}' to {}", profileName, this.activeContextLabel);
        return true;
    }

    public synchronized boolean saveCurrentContextAsProfile(String requestedName) {
        if (this.activeContextKey == null) {
            this.onWorldJoin();
        }
        if (this.activeContextKey == null || requestedName == null) {
            return false;
        }
        String profileName = requestedName.trim().toLowerCase(Locale.ROOT);
        if (!ConfigManager.isValidName(profileName)) {
            return false;
        }
        if (!this.configManager.saveProfileWithoutSwitching(profileName)) {
            return false;
        }
        return this.bindCurrentContextToProfile(profileName);
    }

    public synchronized boolean saveCurrentContextModules() {
        if (this.activeContextKey == null || !this.bindings.containsKey(this.activeContextKey)) {
            return false;
        }
        JsonElement modules = this.moduleManager.toJson();
        if (modules == null || !modules.isJsonObject()) {
            return false;
        }
        this.writeContextModules(this.activeContextKey, modules.getAsJsonObject());
        return true;
    }

    public synchronized boolean unbindCurrentContext() {
        if (this.activeContextKey == null) {
            return false;
        }
        this.bindings.remove(this.activeContextKey);
        this.saveBindings();
        try {
            Files.deleteIfExists(this.contextModulesPath(this.activeContextKey));
        } catch (IOException e) {
            LOGGER.warn("Could not remove saved settings for {}", this.activeContextLabel, e);
        }
        this.configManager.setContextProfileActive(false);
        this.restoreBaselineModules();
        return true;
    }

    public synchronized void onProfileDeleted(String deletedProfile) {
        if (deletedProfile == null) {
            return;
        }
        String name = deletedProfile.trim().toLowerCase(Locale.ROOT);
        boolean activeBindingDeleted = this.activeContextKey != null
                && name.equals(this.bindings.get(this.activeContextKey));
        boolean changed = this.bindings.entrySet().removeIf(entry -> name.equals(entry.getValue()));
        if (changed) {
            this.saveBindings();
        }
        if (activeBindingDeleted) {
            try {
                Files.deleteIfExists(this.contextModulesPath(this.activeContextKey));
            } catch (IOException ignored) {
                // Best effort: the binding is already gone from bindings.json.
            }
            this.configManager.setContextProfileActive(false);
            this.restoreBaselineModules();
        }
    }

    public synchronized void clearAll() {
        this.bindings.clear();
        try {
            if (Files.exists(this.directory)) {
                try (Stream<Path> paths = Files.walk(this.directory)) {
                    paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                            // Best effort during a full wipe.
                        }
                    });
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Could not clear context config data", e);
        }
        this.configManager.setContextProfileActive(false);
        if (this.activeContextKey != null) {
            this.restoreBaselineModules();
        }
        this.activeContextKey = null;
        this.activeContextLabel = null;
    }

    private void finishActiveContext() {
        if (this.activeContextKey == null) {
            return;
        }
        if (this.bindings.containsKey(this.activeContextKey)) {
            this.saveActiveContextModules();
            this.restoreBaselineModules();
            this.writeBaselineModulesToGlobalProfile();
        }
        this.configManager.setContextProfileActive(false);
        this.activeContextKey = null;
        this.activeContextLabel = null;
        this.captureGlobalBaseline();
    }

    private void saveActiveContextModules() {
        if (this.activeContextKey == null || !this.bindings.containsKey(this.activeContextKey)) {
            return;
        }
        JsonElement modules = this.moduleManager.toJson();
        if (modules == null || !modules.isJsonObject()) {
            return;
        }
        this.writeContextModules(this.activeContextKey, modules.getAsJsonObject());
    }

    private void restoreBaselineModules() {
        if (this.baselineModules != null) {
            this.moduleManager.fromJson(this.baselineModules.deepCopy());
        }
    }

    private ContextRef resolveCurrentContext() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return null;
        }
        IntegratedServer integratedServer = mc.getSingleplayerServer();
        if (integratedServer != null) {
            try {
                String worldPath = integratedServer.getWorldPath(LevelResource.ROOT)
                        .toAbsolutePath().normalize().toString();
                String label = integratedServer.getWorldData().getLevelName();
                return new ContextRef("world_" + sha256(worldPath), "World: " + label);
            } catch (Throwable t) {
                LOGGER.warn("Could not identify the active singleplayer save", t);
            }
        }
        ServerData server = mc.getCurrentServer();
        if (server == null || server.ip == null || server.ip.isBlank()) {
            return null;
        }
        String address = normalizeAddress(server.ip);
        return new ContextRef("server_" + sha256(address), "Server: " + server.ip.trim());
    }

    private static String normalizeAddress(String address) {
        String normalized = address.trim().toLowerCase(Locale.ROOT);
        if (normalized.endsWith(":25565")) {
            normalized = normalized.substring(0, normalized.length() - ":25565".length());
        }
        while (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                hex.append(String.format(Locale.ROOT, "%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private JsonObject readProfileModules(String profileName) {
        if (!ConfigManager.isValidName(profileName)) {
            return null;
        }
        Path profilePath = this.configManager.getConfigFolder()
                .resolve("configs").resolve(profileName).resolve("modules.json");
        return readJsonObject(profilePath, "Could not read modules from config profile '" + profileName + "'");
    }

    private JsonObject readContextModules(String contextKey) {
        return readJsonObject(this.contextModulesPath(contextKey), "Could not read settings for context " + contextKey);
    }

    private static JsonObject readJsonObject(Path path, String warning) {
        if (!Files.isRegularFile(path)) {
            return null;
        }
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(path));
            return parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
        } catch (Exception e) {
            LOGGER.warn(warning, e);
            return null;
        }
    }

    private void writeContextModules(String contextKey, JsonObject modules) {
        this.writeJsonAtomically(this.contextModulesPath(contextKey), modules);
    }

    private Path contextModulesPath(String contextKey) {
        if (contextKey == null || !contextKey.matches("(server|world)_[0-9a-f]{64}")) {
            throw new IllegalArgumentException("Invalid context key");
        }
        return this.modulesDirectory.resolve(contextKey + ".json");
    }

    private void loadBindings() {
        this.bindings.clear();
        if (!Files.isRegularFile(this.bindingsFile)) {
            return;
        }
        try {
            JsonElement root = JsonParser.parseString(Files.readString(this.bindingsFile));
            if (root == null || !root.isJsonObject()) {
                return;
            }
            JsonElement bindingsElement = root.getAsJsonObject().get("bindings");
            if (bindingsElement == null || !bindingsElement.isJsonObject()) {
                return;
            }
            for (Map.Entry<String, JsonElement> entry : bindingsElement.getAsJsonObject().entrySet()) {
                String key = entry.getKey();
                JsonElement value = entry.getValue();
                if (key == null || !key.matches("(server|world)_[0-9a-f]{64}")
                        || value == null || !value.isJsonPrimitive()) {
                    continue;
                }
                String profile = value.getAsString().trim().toLowerCase(Locale.ROOT);
                if (ConfigManager.isValidName(profile)) {
                    this.bindings.put(key, profile);
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Could not read context config bindings", e);
        }
    }

    private void saveBindings() {
        JsonObject root = new JsonObject();
        root.addProperty("format", 1);
        JsonObject values = new JsonObject();
        this.bindings.forEach(values::addProperty);
        root.add("bindings", values);
        this.writeJsonAtomically(this.bindingsFile, root);
    }

    private void writeBaselineModulesToGlobalProfile() {
        if (this.baselineModules == null || !ConfigManager.isValidName(this.baselineProfile)) {
            return;
        }
        Path path = this.configManager.getConfigFolder()
                .resolve("configs").resolve(this.baselineProfile).resolve("modules.json");
        this.writeJsonAtomically(path, this.baselineModules);
    }

    private static void writeJsonAtomically(Path destination, JsonObject json) {
        if (destination == null || json == null) {
            return;
        }
        Path temporary = null;
        try {
            Files.createDirectories(destination.getParent());
            temporary = Files.createTempFile(destination.getParent(), ".context-", ".tmp");
            Files.writeString(temporary, GSON.toJson(json));
            try {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            LOGGER.error("Could not write context config file {}", destination, e);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException ignored) {
                    // Temp file cleanup is best effort.
                }
            }
        }
    }

    private static void mergeModuleSettings(JsonObject target, JsonObject source) {
        if (target == null || source == null) {
            return;
        }
        for (Map.Entry<String, JsonElement> moduleEntry : source.entrySet()) {
            JsonElement sourceModule = moduleEntry.getValue();
            if (sourceModule == null || !sourceModule.isJsonObject()) {
                target.add(moduleEntry.getKey(), sourceModule == null ? null : sourceModule.deepCopy());
                continue;
            }
            JsonObject targetModule = target.has(moduleEntry.getKey())
                    && target.get(moduleEntry.getKey()).isJsonObject()
                    ? target.getAsJsonObject(moduleEntry.getKey()) : new JsonObject();
            for (Map.Entry<String, JsonElement> setting : sourceModule.getAsJsonObject().entrySet()) {
                targetModule.add(setting.getKey(),
                        setting.getValue() == null ? null : setting.getValue().deepCopy());
            }
            target.add(moduleEntry.getKey(), targetModule);
        }
    }

    private record ContextRef(String key, String label) {
    }
}
