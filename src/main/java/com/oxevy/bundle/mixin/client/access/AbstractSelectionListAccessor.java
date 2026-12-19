package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import java.util.List;

@Mixin(AbstractSelectionList.class)
public interface AbstractSelectionListAccessor {
    @Accessor("children")
    List<?> oxevybundle$children();

    @Accessor("defaultEntryHeight")
    int oxevybundle$entryHeight();

    @Invoker("swap")
    void oxevybundle$swap(int from, int to);
}
