package me.alpha432.oxevy.mixin.chat;

import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.modules.client.NickChangerModule;
import me.alpha432.oxevy.util.player.PlayerBadges;
import net.minecraft.client.Minecraft;
//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public class MixinPlayerTabOverlay {

    private static final Identifier OXEVY_ICON = Identifier.fromNamespaceAndPath("oxevy", "textures/oxevy-icon.png");

    //? if >= 26.3 {
    /*private static final String PING_ICON = "extractPingIcon(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIILnet/minecraft/client/multiplayer/PlayerInfo;)V";
    *///?} else {
    private static final String PING_ICON = "renderPingIcon(Lnet/minecraft/client/gui/GuiGraphics;IIILnet/minecraft/client/multiplayer/PlayerInfo;)V";
    //?}

    @Inject(method = "getNameForDisplay(Lnet/minecraft/client/multiplayer/PlayerInfo;)Lnet/minecraft/network/chat/Component;", at = @At("RETURN"), cancellable = true)
    private void addBadgeToTabName(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        String name = info.getProfile().name();
        Component display = cir.getReturnValue();

        String badge = PlayerBadges.getBadge(name);
        if (!badge.isEmpty()) {
            display = Component.literal(badge + " ").append(display.copy());
        }

        NickChangerModule nickChanger = Oxevy.moduleManager.getModuleByClass(NickChangerModule.class);
        if (nickChanger != null && nickChanger.tab.getValue()) {
            display = nickChanger.replace(display);
        }

        cir.setReturnValue(display);
    }

    @Inject(method = PING_ICON, at = @At("HEAD"))
    //? if >= 26.3 {
    /*private void drawOxevyIcon(GuiGraphicsExtractor graphics, int columnWidth, int nameX, int y, PlayerInfo info, CallbackInfo ci) {
    *///?} else {
    private void drawOxevyIcon(GuiGraphics graphics, int columnWidth, int nameX, int y, PlayerInfo info, CallbackInfo ci) {
    //?}
        Player self = Minecraft.getInstance().player;
        if (self == null) return;

        String name = info.getProfile().name();
        if (!self.getUUID().equals(info.getProfile().id()) && !Oxevy.oxevyUsersManager.isKnown(name)) return;

        int iconSize = 9;
        int nameDrawX = nameX + 18;
        int nameWidth = Minecraft.getInstance().font.width(Component.literal(name));
        int iconX = Math.min(nameDrawX + nameWidth + 2, nameX + columnWidth - 12);
        graphics.blit(RenderPipelines.GUI_TEXTURED, OXEVY_ICON, iconX, y, 0f, 0f, iconSize, iconSize, iconSize, iconSize);
    }
}
