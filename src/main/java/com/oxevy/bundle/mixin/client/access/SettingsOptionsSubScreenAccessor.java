package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OptionsSubScreen.class)
public interface SettingsOptionsSubScreenAccessor {
    @Accessor("lastScreen")
    Screen oxevybundle$lastScreen();
}
