package com.oxevy.bundle.mixin.client;

import net.minecraft.client.gui.screens.Screen;
import com.oxevy.bundle.client.gui.ClientWatermark;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;

@Mixin(Screen.class)
public class MixinScreenWatermark {
    @Inject(
        method = "extractRenderStateWithTooltipAndSubtitles",
        at = @At("TAIL")
    )
    private void oxevybundle$drawWatermark(
        GuiGraphicsExtractor graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        ClientWatermark.render(graphics, (Screen) (Object) this);
    }
}
*///?} else {
import net.minecraft.client.gui.GuiGraphics;

@Mixin(Screen.class)
public class MixinScreenWatermark {
    @Inject(
        method = "renderWithTooltipAndSubtitles",
        at = @At("TAIL")
    )
    private void oxevybundle$drawWatermark(
        GuiGraphics graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        ClientWatermark.render(graphics, (Screen) (Object) this);
    }
}
//?}
