package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.gui.components.SpriteIconButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.components.WidgetSprites;

@Mixin(SpriteIconButton.class)
public interface SpriteIconButtonAccessor {
    @Accessor("sprite")
    WidgetSprites oxevybundle$sprite();

    @Accessor("spriteWidth")
    int oxevybundle$spriteWidth();

    @Accessor("spriteHeight")
    int oxevybundle$spriteHeight();
}
