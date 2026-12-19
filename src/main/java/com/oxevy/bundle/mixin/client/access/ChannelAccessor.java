package com.oxevy.bundle.mixin.client.access;

import com.mojang.blaze3d.audio.Channel;
import java.util.concurrent.atomic.AtomicBoolean;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Channel.class)
public interface ChannelAccessor {
    @Accessor("source")
    int oxevybundle$source();

    @Accessor("initialized")
    AtomicBoolean oxevybundle$initialized();
}
