package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ControlsScreen.class)
public interface SettingsInputControlsAccessor {
    @Invoker("options")
    static OptionInstance<?>[] oxevybundle$options(Options options) {
        throw new AssertionError();
    }
}
