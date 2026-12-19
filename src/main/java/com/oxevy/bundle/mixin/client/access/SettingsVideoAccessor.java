package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(VideoSettingsScreen.class)
public interface SettingsVideoAccessor {
    @Invoker("displayOptions")
    static OptionInstance<?>[] oxevybundle$displayOptions(Options options) {
        throw new AssertionError();
    }

    @Invoker("qualityOptions")
    static OptionInstance<?>[] oxevybundle$qualityOptions(Options options) {
        throw new AssertionError();
    }

    @Invoker("preferenceOptions")
    static OptionInstance<?>[] oxevybundle$preferenceOptions(Options options) {
        throw new AssertionError();
    }
}
