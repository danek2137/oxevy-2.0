package com.oxevy.bundle.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import com.oxevy.bundle.client.gui.MainMenuReplacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;

@Mixin(GenericMessageScreen.class)
public class MixinGenericMessageScreen {
    @Inject(
        method = "extractBackground",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oxevybundle$darkJoinLeaveBackground(
        GuiGraphicsExtractor graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        if (!MainMenuReplacement.enabled() || Minecraft.getInstance().level != null) return;
        Screen self = (Screen) (Object) this;
        graphics.fill(0, 0, self.width, self.height, 0xFF0B1013);
        ci.cancel();
    }
}
*///?} else {
import net.minecraft.client.gui.GuiGraphics;

@Mixin(GenericMessageScreen.class)
public class MixinGenericMessageScreen {
    @Inject(
        method = "renderBackground",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oxevybundle$darkJoinLeaveBackground(
        GuiGraphics graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        if (!MainMenuReplacement.enabled() || Minecraft.getInstance().level != null) return;
        Screen self = (Screen) (Object) this;
        graphics.fill(0, 0, self.width, self.height, 0xFF0B1013);
        ci.cancel();
    }
}
//?}
