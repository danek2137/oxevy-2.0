package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Tooltip.class)
public interface SettingsTooltipAccessor {
    @Accessor("message")
    Component oxevybundle$message();
}
