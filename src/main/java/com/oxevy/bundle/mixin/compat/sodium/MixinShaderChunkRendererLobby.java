package com.oxevy.bundle.mixin.compat.sodium;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.caffeinemc.mods.sodium.client.gl.shader.GlProgram;
import net.caffeinemc.mods.sodium.client.gl.shader.uniform.GlUniformFloat2v;
import net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderInterface;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderOptions;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import com.oxevy.bundle.client.lobby.LobbySodiumWave;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer", remap = false)
public abstract class MixinShaderChunkRendererLobby {
    @Unique
    private static final Logger oxevybundle$LOGGER = LogManager.getLogger("Oxevy bundle/Lobby");
    @Unique
    private static final String oxevybundle$LOBBY_PATH = "oxevybundle_lobby/block_layer_opaque";
    @Unique
    private static final String oxevybundle$WAVE_UNIFORM = "u_PolyLobbyWave";

    @Unique
    private static boolean oxevybundle$resolved;
    @Unique
    private static MethodHandle oxevybundle$createShader;
    @Unique
    private static MethodHandle oxevybundle$activeProgram;

    @Unique
    private final Map<ChunkShaderOptions, GlProgram<ChunkShaderInterface>> oxevybundle$lobbyPrograms = new HashMap<>();
    @Unique
    private final Map<GlProgram<ChunkShaderInterface>, GlUniformFloat2v> oxevybundle$waveUniforms = new IdentityHashMap<>();

    @Unique
    private static boolean oxevybundle$resolve() {
        if (!oxevybundle$resolved) {
            oxevybundle$resolved = true;
            try {
                Method create = ShaderChunkRenderer.class.getDeclaredMethod("createShader", String.class, ChunkShaderOptions.class);
                create.setAccessible(true);
                Field active = ShaderChunkRenderer.class.getDeclaredField("activeProgram");
                active.setAccessible(true);
                MethodHandles.Lookup lookup = MethodHandles.lookup();
                oxevybundle$activeProgram = lookup.unreflectGetter(active);
                oxevybundle$createShader = lookup.unreflect(create);
            } catch (Throwable error) {
                oxevybundle$createShader = null;
                oxevybundle$activeProgram = null;
                LobbySodiumWave.fail("Sodium's ShaderChunkRenderer has no createShader(String, ChunkShaderOptions) or activeProgram", error);
            }
        }
        return oxevybundle$createShader != null;
    }

    @Inject(method = "compileProgram(Lnet/caffeinemc/mods/sodium/client/render/chunk/shader/ChunkShaderOptions;)Lnet/caffeinemc/mods/sodium/client/gl/shader/GlProgram;", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private void oxevybundle$lobbyProgram(ChunkShaderOptions options, CallbackInfoReturnable<GlProgram<ChunkShaderInterface>> cir) {
        if (!LobbySodiumWave.active()) {
            return;
        }
        GlProgram<ChunkShaderInterface> program = this.oxevybundle$lobbyPrograms.get(options);
        if (program == null) {
            program = this.oxevybundle$buildLobbyProgram(options);
        }
        if (program != null) {
            cir.setReturnValue(program);
        }
    }

    @Unique
    @SuppressWarnings("unchecked")
    private GlProgram<ChunkShaderInterface> oxevybundle$buildLobbyProgram(ChunkShaderOptions options) {
        if (!oxevybundle$resolve()) {
            return null;
        }
        GlProgram<ChunkShaderInterface> program;
        GlUniformFloat2v wave;
        try {
            Object built = oxevybundle$createShader.invoke((Object) this, oxevybundle$LOBBY_PATH, options);
            program = (GlProgram<ChunkShaderInterface>) built;
            wave = program.bindUniformOptional(oxevybundle$WAVE_UNIFORM, GlUniformFloat2v::new);
        } catch (Throwable error) {
            LobbySodiumWave.fail("building the lobby chunk program", error);
            return null;
        }
        if (wave == null || !LobbySodiumWave.active()) {
            program.delete();
            if (wave == null) {
                LobbySodiumWave.fail("the lobby chunk program has no " + oxevybundle$WAVE_UNIFORM, null);
            }
            return null;
        }
        this.oxevybundle$lobbyPrograms.put(options, program);
        this.oxevybundle$waveUniforms.put(program, wave);
        oxevybundle$LOGGER.info("Built Sodium lobby chunk program for pass {}", options.pass());
        return program;
    }

    @Inject(method = "begin", at = @At("TAIL"), remap = false, require = 0, expect = 0)
    private void oxevybundle$lobbyWave(CallbackInfo ci) {
        if (this.oxevybundle$waveUniforms.isEmpty() || oxevybundle$activeProgram == null) {
            return;
        }
        Object active;
        try {
            active = oxevybundle$activeProgram.invoke((Object) this);
        } catch (Throwable error) {
            return;
        }
        GlUniformFloat2v wave = this.oxevybundle$waveUniforms.get(active);
        if (wave != null) {
            wave.set(LobbySodiumWave.seconds(), LobbySodiumWave.aim());
        }
    }

    @Inject(method = "delete", at = @At("TAIL"), remap = false, require = 0, expect = 0)
    private void oxevybundle$deleteLobbyPrograms(CallbackInfo ci) {
        this.oxevybundle$lobbyPrograms.values().forEach(GlProgram::delete);
        this.oxevybundle$lobbyPrograms.clear();
        this.oxevybundle$waveUniforms.clear();
    }
}
