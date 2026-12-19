package com.oxevy.bundle.mixin.compat.sodium;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import java.util.regex.Pattern;
import net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader;
import net.minecraft.resources.Identifier;
import com.oxevy.bundle.client.lobby.LobbySodiumWave;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader", remap = false)
public abstract class MixinShaderLoaderLobby {
    @Unique
    private static final String oxevybundle$REQUEST = "oxevybundle_lobby/";
    @Unique
    private static final String oxevybundle$NAMESPACE = "oxevybundle";
    @Unique
    private static final String oxevybundle$LOBBY = "sodium_lobby/";
    @Unique
    private static final Pattern oxevybundle$CHUNK_FADE = Pattern.compile("\\bfadeFactor\\s*=\\s*([^;]*);");

    @ModifyVariable(method = "loadShader", at = @At("HEAD"), argsOnly = true, remap = false, require = 0, expect = 0)
    private static Identifier oxevybundle$lobbyShaderId(Identifier name) {
        if (!"sodium".equals(name.getNamespace()) || !name.getPath().startsWith(oxevybundle$REQUEST)) {
            return name;
        }
        return Identifier.fromNamespaceAndPath(oxevybundle$NAMESPACE, oxevybundle$LOBBY + name.getPath().substring(oxevybundle$REQUEST.length()));
    }

    @Inject(method = "getShaderSource", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private static void oxevybundle$lobbyShaderSource(Identifier name, CallbackInfoReturnable<String> cir) {
        if (!oxevybundle$NAMESPACE.equals(name.getNamespace()) || !name.getPath().startsWith(oxevybundle$LOBBY)) {
            return;
        }
        String file = name.getPath().substring(oxevybundle$LOBBY.length());
        String source = ShaderLoader.getShaderSource(Identifier.fromNamespaceAndPath("sodium", "blocks/" + file));
        String patched;
        if (file.endsWith(".vsh")) {
            patched = LobbySodiumWave.patchVertex(source, LobbySodiumWave.Flavour.GL);
            if (patched != null) {
                patched = oxevybundle$CHUNK_FADE.matcher(patched).replaceAll("fadeFactor = u_PolyLobbyWave.x >= 0.0 ? 1.0 : ($1);");
            }
        } else {
            patched = LobbySodiumWave.patchFragment(source, source.contains(LobbySodiumWave.Flavour.GL_DIFFUSE.getFragmentAnchor()) ? LobbySodiumWave.Flavour.GL_DIFFUSE : LobbySodiumWave.Flavour.GL);
        }
        cir.setReturnValue(patched != null ? patched : source);
    }
}
