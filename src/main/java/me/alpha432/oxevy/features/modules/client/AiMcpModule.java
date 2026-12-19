package me.alpha432.oxevy.features.modules.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.commands.Command;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;

public class AiMcpModule extends Module {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final long HANDSHAKE_TIMEOUT_MS = 30000L;
    private static final long CALL_TIMEOUT_MS = 120000L;

    public final Setting<String> serverCommand = this.str("Command", "claude mcp serve");
    public final Setting<String> toolName = this.str("Tool", "chat");

    private final Map<Integer, CompletableFuture<JsonObject>> pending = new ConcurrentHashMap<>();
    private final AtomicInteger ids = new AtomicInteger(1);
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Oxevy-MCP");
        t.setDaemon(true);
        return t;
    });
    private Process process;
    private BufferedWriter out;
    private List<JsonObject> tools = List.of();
    private volatile boolean ready;

    public AiMcpModule() {
        super("AI", "Ask an AI through an MCP server (.ai <prompt>)", Module.Category.CLIENT);
    }

    public void ask(String prompt) {
        this.executor.execute(() -> {
            try {
                this.reply(this.askBlocking(prompt));
            } catch (Throwable t) {
                this.reply("{red}AI error: {gray}" + t.getMessage());
            }
        });
    }

    private synchronized String askBlocking(String prompt) throws Exception {
        this.ensureConnected();
        JsonObject tool = this.pickTool();
        String name = tool.get("name").getAsString();
        String argName = firstStringProperty(tool);
        JsonObject arguments = new JsonObject();
        arguments.addProperty(argName != null ? argName : "prompt", prompt);
        JsonObject params = new JsonObject();
        params.addProperty("name", name);
        params.add("arguments", arguments);
        JsonObject result = this.request("tools/call", params, CALL_TIMEOUT_MS);
        StringBuilder text = new StringBuilder();
        if (result.has("content")) {
            for (JsonElement el : result.getAsJsonArray("content")) {
                JsonObject part = el.getAsJsonObject();
                if (!part.has("text")) continue;
                text.append(part.get("text").getAsString()).append('\n');
            }
        }
        if (text.length() == 0 && result.has("isError") && result.get("isError").getAsBoolean()) {
            text.append("Tool call failed: ").append(result);
        }
        return text.length() > 0 ? text.toString().trim() : "No response from " + name;
    }

    private synchronized void ensureConnected() throws Exception {
        if (this.ready) {
            return;
        }
        String command = this.serverCommand.getValue().trim();
        if (command.isEmpty()) {
            throw new IllegalStateException("Set the AI module Command first");
        }
        try {
            this.process = new ProcessBuilder(command.split("\\s+")).start();
            this.out = new BufferedWriter(new OutputStreamWriter(this.process.getOutputStream(), StandardCharsets.UTF_8));
            Thread reader = new Thread(this::readLoop, "Oxevy-MCP-Reader");
            reader.setDaemon(true);
            reader.start();
            JsonObject params = new JsonObject();
            params.addProperty("protocolVersion", "2025-06-18");
            params.add("capabilities", new JsonObject());
            JsonObject clientInfo = new JsonObject();
            clientInfo.addProperty("name", "oxevy");
            clientInfo.addProperty("version", "7.3");
            params.add("clientInfo", clientInfo);
            this.request("initialize", params, HANDSHAKE_TIMEOUT_MS);
            JsonObject done = new JsonObject();
            done.addProperty("jsonrpc", "2.0");
            done.addProperty("method", "notifications/initialized");
            this.send(done);
            JsonObject list = this.request("tools/list", new JsonObject(), HANDSHAKE_TIMEOUT_MS);
            this.tools = new ArrayList<>();
            if (list.has("tools")) {
                for (JsonElement el : list.getAsJsonArray("tools")) {
                    this.tools.add(el.getAsJsonObject());
                }
            }
            if (this.tools.isEmpty()) {
                throw new IllegalStateException("The MCP server exposes no tools");
            }
            this.ready = true;
            Oxevy.LOGGER.info("[AI] MCP server connected with {} tools", this.tools.size());
        } catch (Throwable t) {
            this.closeQuietly();
            throw t;
        }
    }

    private void readLoop() {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(this.process.getInputStream(), StandardCharsets.UTF_8));
            String line;
            while (this.process.isAlive() && (line = in.readLine()) != null) {
                if ((line = line.trim()).isEmpty()) continue;
                JsonObject message;
                try {
                    message = JsonParser.parseString(line).getAsJsonObject();
                } catch (RuntimeException ignored) {
                    continue;
                }
                if (message.has("id") && message.get("id").isJsonPrimitive() && !message.has("method")) {
                    CompletableFuture<JsonObject> future = this.pending.remove(message.get("id").getAsInt());
                    if (future == null) continue;
                    future.complete(message);
                    continue;
                }
                if (!message.has("method") || !message.has("id")) continue;
                this.respondToServer(message);
            }
        } catch (Exception ignored) {
        }
    }

    private synchronized void respondToServer(JsonObject request) {
        JsonObject response = new JsonObject();
        response.addProperty("jsonrpc", "2.0");
        response.add("id", request.get("id"));
        JsonObject error = new JsonObject();
        error.addProperty("code", -32601);
        error.addProperty("message", "Oxevy MCP client does not support " + request.get("method").getAsString());
        response.add("error", error);
        try {
            this.send(response);
        } catch (Exception ignored) {
        }
    }

    private JsonObject request(String method, JsonObject params, long timeoutMs) throws Exception {
        int id = this.ids.getAndIncrement();
        JsonObject envelope = new JsonObject();
        envelope.addProperty("jsonrpc", "2.0");
        envelope.addProperty("id", id);
        envelope.addProperty("method", method);
        envelope.add("params", params);
        CompletableFuture<JsonObject> future = new CompletableFuture<>();
        this.pending.put(id, future);
        try {
            this.send(envelope);
            JsonObject response = future.get(timeoutMs, TimeUnit.MILLISECONDS);
            if (response.has("error")) {
                throw new IllegalStateException(response.get("error").toString());
            }
            return response.has("result") ? response.getAsJsonObject("result") : new JsonObject();
        } catch (TimeoutException e) {
            this.pending.remove(id);
            throw new IllegalStateException("MCP server did not answer " + method + " within " + timeoutMs / 1000L + "s");
        }
    }

    private synchronized void send(JsonObject message) throws Exception {
        this.out.write(GSON.toJson(message));
        this.out.write(10);
        this.out.flush();
    }

    private JsonObject pickTool() {
        String wanted = this.toolName.getValue().trim();
        for (JsonObject tool : this.tools) {
            if (!tool.has("name") || !tool.get("name").getAsString().equalsIgnoreCase(wanted)) continue;
            return tool;
        }
        for (JsonObject tool : this.tools) {
            if (firstStringProperty(tool) == null) continue;
            return tool;
        }
        return this.tools.get(0);
    }

    private static String firstStringProperty(JsonObject tool) {
        JsonElement schema = tool.get("inputSchema");
        if (schema == null || !schema.isJsonObject()) {
            return null;
        }
        JsonElement properties = schema.getAsJsonObject().get("properties");
        if (properties == null || !properties.isJsonObject()) {
            return null;
        }
        for (Map.Entry<String, JsonElement> entry : properties.getAsJsonObject().entrySet()) {
            JsonElement value = entry.getValue();
            JsonElement type = value.isJsonObject() ? value.getAsJsonObject().get("type") : null;
            if (type == null || !type.getAsString().equals("string")) continue;
            return entry.getKey();
        }
        return null;
    }

    private void reply(String message) {
        String[] lines = message.split("\n");
        mc.execute(() -> {
            for (String line : lines) {
                Command.sendMessage("{gray}" + line.trim());
            }
        });
    }

    @Override
    public void onDisable() {
        this.executor.execute(this::closeQuietly);
    }

    private synchronized void closeQuietly() {
        this.ready = false;
        this.tools = List.of();
        for (CompletableFuture<JsonObject> future : this.pending.values()) {
            future.completeExceptionally(new IllegalStateException("MCP server closed"));
        }
        this.pending.clear();
        try {
            if (this.out != null) {
                this.out.close();
            }
        } catch (Exception ignored) {
        }
        if (this.process != null) {
            this.process.destroyForcibly();
            this.process = null;
        }
    }
}
