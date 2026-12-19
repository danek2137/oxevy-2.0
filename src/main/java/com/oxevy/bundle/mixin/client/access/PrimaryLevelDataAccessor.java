package com.oxevy.bundle.mixin.client.access;

import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PrimaryLevelData.class)
public interface PrimaryLevelDataAccessor {
    @Accessor("settings")
    LevelSettings oxevybundle$getSettings();

    @Mutable
    @Accessor("settings")
    void oxevybundle$setSettings(LevelSettings settings);
}
