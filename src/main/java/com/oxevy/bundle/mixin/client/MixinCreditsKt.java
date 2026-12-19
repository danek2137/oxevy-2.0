package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.oxevy.bundle.client.gui.OxevyCredits;
import org.objectweb.asm.Opcodes;
import org.polyfrost.oneconfig.internal.ui.screens.CreditsKt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(value = CreditsKt.class, remap = false)
public class MixinCreditsKt {
    // the credits page reads the hardcoded OneConfig team list; show Oxevy's authors instead
    @ModifyExpressionValue(
        method = "Credits(Landroidx/compose/runtime/Composer;I)V",
        at = @At(value = "FIELD", target = "Lorg/polyfrost/oneconfig/internal/ui/screens/CreditsKt;people:Ljava/util/List;", opcode = Opcodes.GETSTATIC)
    )
    private static List<?> oxevy$people(List<?> original) {
        return OxevyCredits.people();
    }

    // "made by Polyfrost" branding in the masthead: drop the by-polyfrost logo
    @ModifyExpressionValue(
        method = "Masthead(Landroidx/compose/runtime/Composer;I)V",
        at = @At(
            value = "INVOKE",
            target = "Lorg/polyfrost/oneconfig/internal/ui/components/IconKt;rememberSvgResourcePainter(Ljava/lang/String;Landroidx/compose/runtime/Composer;I)Landroidx/compose/ui/graphics/painter/Painter;",
            ordinal = 1
        )
    )
    private static Object oxevy$noPolyfrostLogo(Object original) {
        return null;
    }

    // ...and the "by" text next to it
    @WrapWithCondition(
        method = "Masthead(Landroidx/compose/runtime/Composer;I)V",
        at = @At(
            value = "INVOKE",
            target = "Lorg/polyfrost/oneconfig/internal/ui/components/TextKt;Text-6SQ8J_4(Ljava/lang/Object;Landroidx/compose/ui/Modifier;JJLandroidx/compose/ui/unit/TextUnit;FLandroidx/compose/ui/text/font/FontWeight;IIILandroidx/compose/ui/graphics/ColorProducer;Landroidx/compose/runtime/Composer;III)V"
        )
    )
    private static boolean oxevy$noByText(Object text, androidx.compose.ui.Modifier modifier, long a, long b, androidx.compose.ui.unit.TextUnit textUnit, float size, Object weight, int i1, int i2, int i3, Object color, androidx.compose.runtime.Composer composer, int changed1, int changed2, int changed3) {
        return false;
    }
}
