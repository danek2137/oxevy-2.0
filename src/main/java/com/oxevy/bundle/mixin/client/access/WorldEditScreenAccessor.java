package com.oxevy.bundle.mixin.client.access;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.world.level.storage.LevelStorageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(EditWorldScreen.class)
public interface WorldEditScreenAccessor {
    @Accessor("callback")
    BooleanConsumer oxevybundleCallback();

    @Accessor("levelAccess")
    LevelStorageSource.LevelStorageAccess oxevybundleLevelAccess();

    @Accessor("nameEdit")
    EditBox oxevybundleNameEdit();

    @Invoker("onRename")
    void oxevybundleOnRename(String name);
}
