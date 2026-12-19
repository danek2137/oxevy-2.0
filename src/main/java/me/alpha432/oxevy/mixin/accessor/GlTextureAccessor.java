package me.alpha432.oxevy.mixin.accessor;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if >= 26.3 {
/*import com.mojang.renderpearl.backend.opengl.GlTexture;
*///?} else {
import com.mojang.blaze3d.opengl.GlTexture;
//?}

@Mixin(GlTexture.class)
public interface GlTextureAccessor {
    // 26.3's GlTexture has no firstFboId; the underlying gl texture id is `id`.
    //? if >= 26.3 {
    /*@Accessor("id")
    *///?} else {
    @Accessor("firstFboId")
    //?}
    int getFirstFboId();
}
