package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Options.class)
public interface OptionsAccessor {
    @Accessor("serverRenderDistance")
    int oxevybundle$serverRenderDistance();
}
