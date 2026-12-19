package com.oxevy.bundle.mixin.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import com.oxevy.bundle.client.featured.FeaturedServerModelsKt;
import com.oxevy.bundle.client.featured.ServerFolders;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Objects;

import net.minecraft.client.gui.screens.ManageServerScreen;

@Mixin(ManageServerScreen.class)
public abstract class MixinManageServerScreen extends Screen {
    @Unique private static final int ROW_HEIGHT = 24;
    @Unique private static final int BOX_WIDTH = 176;
    @Unique private static final int PICK_SIZE = 20;
    @Unique private static final int MAX_FOLDER_LENGTH = 32;

    @Shadow @Final private ServerData serverData;
    @Shadow private EditBox ipEdit;
    @Shadow private EditBox nameEdit;
    @Unique private String oxevybundle$folder;

    protected MixinManageServerScreen(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void oxevybundle$addFolderBox(CallbackInfo ci) {
        int top = this.height / 4 + 72;
        for (var child : children()) {
            if (child instanceof AbstractWidget widget && widget != nameEdit && widget != ipEdit && widget.getY() >= top) {
                widget.setY(widget.getY() + ROW_HEIGHT);
            }
        }

        if (oxevybundle$folder == null) oxevybundle$folder = Objects.requireNonNullElse(ServerFolders.folderOf(serverData.ip), "");
        var box = new EditBox(this.font, this.width / 2 - 100, top, BOX_WIDTH, 20, Component.translatable("oxevybundle.serverFolder"));
        box.setMaxLength(MAX_FOLDER_LENGTH);
        box.setValue(oxevybundle$folder);
        box.setHint(Component.translatable("oxevybundle.serverFolder.hint"));
        box.setTooltip(Tooltip.create(Component.translatable("oxevybundle.serverFolder")));
        box.setResponder(value -> oxevybundle$folder = value);
        addRenderableWidget(box);

        var pick = Button.builder(Component.literal("\u25BC"), button -> box.setValue(oxevybundle$nextFolder(box.getValue())))
            .bounds(this.width / 2 + 100 - PICK_SIZE, top, PICK_SIZE, PICK_SIZE)
            .build();
        pick.setTooltip(Tooltip.create(Component.translatable("oxevybundle.serverFolder.pick")));
        pick.active = !ServerFolders.names().isEmpty();
        addRenderableWidget(pick);
    }

    @Unique
    private static String oxevybundle$nextFolder(String current) {
        var names = ServerFolders.names();
        var trimmed = current.trim();
        int index = -1;
        for (int i = 0; i < names.size(); i++) {
            if (names.get(i).equalsIgnoreCase(trimmed)) {
                index = i;
                break;
            }
        }
        return index + 1 < names.size() ? names.get(index + 1) : "";
    }

    @Inject(method = "onAdd", at = @At("HEAD"))
    private void oxevybundle$saveFolder(CallbackInfo ci) {
        if (oxevybundle$folder == null) return;
        var previous = serverData.ip;
        var address = ipEdit.getValue();
        if (previous != null && !previous.isBlank()
            && !FeaturedServerModelsKt.normalizeServerAddress(previous).equals(FeaturedServerModelsKt.normalizeServerAddress(address))) {
            ServerFolders.forget(previous);
        }
        ServerFolders.setFolder(address, oxevybundle$folder);
    }
}
