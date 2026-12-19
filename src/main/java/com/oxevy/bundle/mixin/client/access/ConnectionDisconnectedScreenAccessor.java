package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(DisconnectedScreen.class)
public interface ConnectionDisconnectedScreenAccessor {
    @Accessor("parent")
    Screen oxevybundleParent();

    @Accessor("details")
    DisconnectionDetails oxevybundleDetails();

    @Accessor("buttonText")
    Component oxevybundleButtonText();
}
