package me.alpha432.oxevy.util;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

/** Bridges the 26.3 GameRenderer camera getter rename. */
public final class CameraUtil {
    private CameraUtil() {
    }

    public static Camera get() {
        //? if >= 26.3 {
        /*return Minecraft.getInstance().gameRenderer.mainCamera();
        *///?} else {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
        //?}
    }
}
