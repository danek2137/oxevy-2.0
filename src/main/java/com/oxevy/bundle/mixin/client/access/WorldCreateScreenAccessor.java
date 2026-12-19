package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.world.level.WorldDataConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CreateWorldScreen.class)
public interface WorldCreateScreenAccessor {
    @Accessor("recreated")
    boolean oxevybundleRecreated();

    @Invoker("onCreate")
    void oxevybundleOnCreate();

    @Invoker("openDataPackSelectionScreen")
    void oxevybundleOpenDataPacks(WorldDataConfiguration configuration);

    @Invoker("openExperimentsScreen")
    void oxevybundleOpenExperiments(WorldDataConfiguration configuration);
}
