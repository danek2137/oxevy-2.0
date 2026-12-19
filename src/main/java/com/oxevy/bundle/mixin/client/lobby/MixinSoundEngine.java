package com.oxevy.bundle.mixin.client.lobby;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import com.oxevy.bundle.client.lobby.LobbySoundGate;
import com.oxevy.bundle.mixin.client.access.ChannelHandleAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundEngine.class)
public class MixinSoundEngine {
    @WrapOperation(method = "play", at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object oxevybundle$bindLobbyChannel(Map<Object, Object> map, Object key, Object value, Operation<Object> original) {
        if (key instanceof SoundInstance sound && value instanceof ChannelAccess.ChannelHandle handle) {
            LobbySoundGate.bind(sound, ((ChannelHandleAccessor) handle).oxevybundle$channel());
        }
        return original.call(map, key, value);
    }
}
