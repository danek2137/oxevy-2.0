package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.components.AbstractSelectionList;
import com.oxevy.bundle.client.gui.MenuPanorama;
import org.spongepowered.asm.mixin.Mixin;

//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;

@Mixin(AbstractSelectionList.class)
public class MixinAbstractSelectionList {
    @WrapMethod(
        method = "extractListBackground"
    )
    private void oxevybundle$keepPanoramaListBackground(
        GuiGraphicsExtractor graphics,
        Operation<Void> original
    ) {
        if (MenuPanorama.backdropDrawn()) {
            AbstractSelectionList<?> list = (AbstractSelectionList<?>) (Object) this;
            graphics.fill(list.getX(), list.getY(), list.getRight(), list.getBottom(), MenuPanorama.LIST_TINT);
            return;
        }
        original.call(graphics);
    }
}
*///?} else {
import net.minecraft.client.gui.GuiGraphics;

@Mixin(AbstractSelectionList.class)
public class MixinAbstractSelectionList {
    @WrapMethod(
        method = "renderListBackground"
    )
    private void oxevybundle$keepPanoramaListBackground(
        GuiGraphics graphics,
        Operation<Void> original
    ) {
        if (MenuPanorama.backdropDrawn()) {
            AbstractSelectionList<?> list = (AbstractSelectionList<?>) (Object) this;
            graphics.fill(list.getX(), list.getY(), list.getRight(), list.getBottom(), MenuPanorama.LIST_TINT);
            return;
        }
        original.call(graphics);
    }
}
//?}
