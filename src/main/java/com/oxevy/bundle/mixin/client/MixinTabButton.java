package com.oxevy.bundle.mixin.client;

import net.minecraft.client.gui.components.TabButton;
import org.spongepowered.asm.mixin.Mixin;

// 26.3 dropped TabButton.renderMenuBackground; the menu backdrop is handled by MixinScreen/MenuPanorama there.
//? if >= 26.3 {
/*@Mixin(TabButton.class)
public class MixinTabButton {
}
*///?} else {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.oxevy.bundle.client.gui.MenuPanorama;

import net.minecraft.client.gui.GuiGraphics;

@Mixin(TabButton.class)
public class MixinTabButton {
    @WrapMethod(
        method = "renderMenuBackground"
    )
    private void oxevybundle$keepPanoramaTabBackground(
        GuiGraphics graphics,
        int x, int y, int right, int bottom, Operation<Void> original
    ) {
        if (MenuPanorama.backdropDrawn()) {
            graphics.fill(x, y, right, bottom, MenuPanorama.LIST_TINT);
            return;
        }
        original.call(graphics, x, y, right, bottom);
    }
}
//?}
