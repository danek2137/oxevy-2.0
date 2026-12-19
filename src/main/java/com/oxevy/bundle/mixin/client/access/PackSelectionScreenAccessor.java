package com.oxevy.bundle.mixin.client.access;

import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PackSelectionScreen.class)
public interface PackSelectionScreenAccessor {
    @Accessor("model")
    PackSelectionModel oxevybundle$model();

    @Accessor("packDir")
    Path oxevybundle$packDir();

    @Accessor("ticksToReload")
    long oxevybundle$ticksToReload();

    @Accessor("ticksToReload")
    void oxevybundle$setTicksToReload(long ticks);

    @Invoker("closeWatcher")
    void oxevybundle$closeWatcher();

    @Invoker("copyPacks")
    static void oxevybundle$copyPacks(Minecraft minecraft, List<Path> files, Path targetDir) {
        throw new AssertionError();
    }
}
