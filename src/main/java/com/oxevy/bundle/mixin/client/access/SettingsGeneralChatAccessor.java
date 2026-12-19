package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChatOptionsScreen.class)
public interface SettingsGeneralChatAccessor {
    @Invoker("options")
    static OptionInstance<?>[] oxevybundle$options(Options options) {
        throw new AssertionError();
    }
}
