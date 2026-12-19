package com.oxevy.bundle.mixin.client.access;

import io.netty.channel.ChannelFuture;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ConnectScreen.class)
public interface ConnectionConnectScreenAccessor {
    @Accessor("parent")
    Screen oxevybundleParent();

    @Accessor("status")
    Component oxevybundleStatus();

    @Accessor("connection")
    Connection oxevybundleConnection();

    @Accessor("channelFuture")
    ChannelFuture oxevybundleChannelFuture();

    @Accessor("channelFuture")
    void oxevybundleSetChannelFuture(ChannelFuture future);

    @Accessor("aborted")
    void oxevybundleSetAborted(boolean aborted);
}
