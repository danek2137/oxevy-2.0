package com.oxevy.bundle.mixin.client.access;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ConfirmScreen.class)
public interface WorldConfirmAccessor {
    @Accessor("message")
    Component oxevybundleMessage();

    @Accessor("yesButtonComponent")
    Component oxevybundleYes();

    @Accessor("noButtonComponent")
    Component oxevybundleNo();

    @Accessor("callback")
    BooleanConsumer oxevybundleCallback();
}
