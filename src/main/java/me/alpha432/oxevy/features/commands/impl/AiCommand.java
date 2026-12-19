package me.alpha432.oxevy.features.commands.impl;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.commands.Command;
import me.alpha432.oxevy.features.modules.client.AiMcpModule;
import me.alpha432.oxevy.manager.CommandManager;

public class AiCommand extends Command {
    public AiCommand() {
        super("ai");
        this.setDescription("Ask the AI module a prompt (.ai <prompt>)");
    }

    @Override
    public void createArgumentBuilder(LiteralArgumentBuilder<CommandManager> builder) {
        builder.then(argument("prompt", StringArgumentType.greedyString()).executes(ctx -> {
            AiMcpModule ai = Oxevy.moduleManager == null ? null : Oxevy.moduleManager.getModuleByClass(AiMcpModule.class);
            if (ai == null) {
                Command.sendMessage("{red}AI module is not loaded.");
                return fail();
            }
            if (!ai.isEnabled()) {
                ai.enable();
            }
            ai.ask(StringArgumentType.getString((CommandContext<CommandManager>) ctx, "prompt"));
            Command.sendMessage("{gray}Asking the AI...");
            return success();
        }));
    }
}
