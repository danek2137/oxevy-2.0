package com.oxevy.bundle.mixin.client.access;

import java.util.function.Function;
import net.minecraft.client.OptionInstance;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OptionInstance.class)
public interface SettingsOptionInstanceAccessor {
    @Accessor("toString")
    Function<Object, Component> oxevybundle$valueLabel();

    @Accessor("tooltip")
    OptionInstance.TooltipSupplier<Object> oxevybundle$tooltip();

    @Accessor("caption")
    Component oxevybundle$caption();
}
