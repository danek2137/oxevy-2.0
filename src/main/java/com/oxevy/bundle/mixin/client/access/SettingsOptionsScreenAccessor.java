package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OptionsScreen.class)
public interface SettingsOptionsScreenAccessor {
    @Accessor("lastScreen")
    Screen oxevybundle$optionsLastScreen();
}
