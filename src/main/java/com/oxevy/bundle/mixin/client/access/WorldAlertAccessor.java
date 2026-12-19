package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AlertScreen.class)
public interface WorldAlertAccessor {
    @Accessor("messageText")
    Component oxevybundleMessage();

    @Accessor("okButton")
    Component oxevybundleOk();

    @Accessor("callback")
    Runnable oxevybundleCallback();
}
