package com.oxevy.bundle.mixin.client.access;

import java.util.function.Consumer;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(PackSelectionModel.class)
public interface PackModelAccessor {
    @Accessor("repository")
    PackRepository oxevybundle$repository();

    @Accessor("output")
    Consumer<PackRepository> oxevybundle$output();

    @Mutable
    @Accessor("onListChanged")
    void oxevybundle$setOnListChanged(Consumer<PackSelectionModel.EntryBase> callback);

    @Invoker("updateRepoSelectedList")
    void oxevybundle$updateRepoSelectedList();
}
