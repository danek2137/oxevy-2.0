package me.alpha432.oxevy.features.commands.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.commands.Command;
import me.alpha432.oxevy.manager.CommandManager;

import java.util.List;
import java.util.StringJoiner;

import static com.mojang.brigadier.arguments.StringArgumentType.getString;
import static com.mojang.brigadier.arguments.StringArgumentType.word;

public class ConfigCommand extends Command {
    public ConfigCommand() {
        super("config", "cfg");
        setDescription("Manages config profiles and per-server/world module configs");
    }

    @Override
    public void createArgumentBuilder(LiteralArgumentBuilder<CommandManager> builder) {
        builder.then(literal("list")
                        .executes(ctx -> {
                            List<String> configs = Oxevy.configManager.listConfigs();
                            StringJoiner joiner = new StringJoiner(", ");
                            String current = Oxevy.configManager.getCurrentConfig();
                            for (String c : configs) {
                                if (c.equals(current)) {
                                    joiner.add("{green}" + c + "{reset}");
                                } else {
                                    joiner.add(c);
                                }
                            }
                            Command.sendMessage("{gray}Available configs: %s", joiner);
                            Command.sendMessage("{gray}Current: {green}%s", current);
                            if (Oxevy.contextConfigManager != null && Oxevy.contextConfigManager.isContextActive()) {
                                Command.sendMessage("{gray}Context: {green}%s", Oxevy.contextConfigManager.getContextStatus());
                            }
                            return success();
                        }))
                .then(literal("context")
                        .executes(ctx -> {
                            if (Oxevy.contextConfigManager == null || !Oxevy.contextConfigManager.isContextActive()) {
                                Command.sendMessage("{gray}Join a server or singleplayer world first.");
                            } else {
                                Command.sendMessage("{gray}Context: {green}%s", Oxevy.contextConfigManager.getContextStatus());
                            }
                            return success();
                        }))
                .then(literal("bind")
                        .then(argument("name", word())
                                .executes(ctx -> {
                                    String name = getString(ctx, "name");
                                    if (Oxevy.contextConfigManager != null
                                            && Oxevy.contextConfigManager.bindCurrentContextToProfile(name)) {
                                        Command.sendMessage("{green}Bound config {gray}%s{green} to {gray}%s",
                                                name, Oxevy.contextConfigManager.getCurrentContextLabel());
                                    } else {
                                        Command.sendMessage("{red}Could not bind config. Join a world/server and verify the profile exists.");
                                    }
                                    return success();
                                })))
                .then(literal("unbind")
                        .executes(ctx -> {
                            if (Oxevy.contextConfigManager != null
                                    && Oxevy.contextConfigManager.unbindCurrentContext()) {
                                Command.sendMessage("{green}Removed the config binding for {gray}%s",
                                        Oxevy.contextConfigManager.getCurrentContextLabel());
                            } else {
                                Command.sendMessage("{red}No bound server/world config to remove.");
                            }
                            return success();
                        }))
                .then(literal("save")
                        .then(argument("name", word())
                                .executes(ctx -> {
                                    String name = getString(ctx, "name");
                                    boolean contextActive = Oxevy.contextConfigManager != null
                                            && Oxevy.contextConfigManager.isContextActive();
                                    boolean saved = contextActive
                                            ? Oxevy.contextConfigManager.saveCurrentContextAsProfile(name)
                                            : Oxevy.configManager.saveProfile(name);
                                    if (saved) {
                                        if (contextActive) {
                                            Command.sendMessage("{green}Saved and assigned config {gray}%s{green} to {gray}%s",
                                                    name, Oxevy.contextConfigManager.getCurrentContextLabel());
                                        } else {
                                            Command.sendMessage("{green}Saved config profile: {gray}%s", name);
                                        }
                                    } else {
                                        Command.sendMessage("{red}Failed to save config profile: {gray}%s", name);
                                    }
                                    return success();
                                })))
                .then(literal("load")
                        .then(argument("name", word())
                                .executes(ctx -> {
                                    String name = getString(ctx, "name");
                                    boolean loaded = Oxevy.contextConfigManager != null
                                            && Oxevy.contextConfigManager.isContextActive()
                                            ? Oxevy.contextConfigManager.bindCurrentContextToProfile(name)
                                            : Oxevy.configManager.loadProfile(name);
                                    if (loaded) {
                                        Command.sendMessage("{green}Loaded config profile: {gray}%s", name);
                                    } else {
                                        Command.sendMessage("{red}Failed to load config profile: {gray}%s", name);
                                    }
                                    return success();
                                })))
                .then(literal("delete")
                        .then(argument("name", word())
                                .executes(ctx -> {
                                    String name = getString(ctx, "name");
                                    if ("default".equalsIgnoreCase(name)) {
                                        Command.sendMessage("{red}Cannot delete the default profile");
                                        return success();
                                    }
                                    if (Oxevy.configManager.deleteProfile(name)) {
                                        Command.sendMessage("{green}Deleted config profile: {gray}%s", name);
                                    } else {
                                        Command.sendMessage("{red}Failed to delete config profile: {gray}%s", name);
                                    }
                                    return success();
                                })));
    }
}
