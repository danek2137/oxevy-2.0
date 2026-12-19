package com.oxevy.bundle.mixin.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.network.chat.Component;
import com.oxevy.bundle.client.featured.FeaturedServerListAccess;
import com.oxevy.bundle.client.featured.FeaturedServerModelsKt;
import com.oxevy.bundle.client.featured.FeaturedServerRowRegistry;
import com.oxevy.bundle.client.featured.FeaturedServers;
import com.oxevy.bundle.client.featured.ServerFolders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.ArrayList;
import java.util.Comparator;

@Mixin(JoinMultiplayerScreen.class)
public abstract class MixinJoinMultiplayerScreen extends Screen {
    @Unique private static final int BUTTON_ROW_WIDTH = 308;
    @Unique private static final int BUTTON_GAP = 4;
    @Unique private static final int VANILLA_BUTTON_WIDTH = 74;
    @Unique private static final int LABEL_PADDING = 8;
    @Unique private static final int SCREEN_MARGIN = 10;

    @Shadow protected ServerSelectionList serverSelectionList;
    @Shadow private Button editButton;
    //? if >= 26.3 {
    /*@Shadow private Button joinButton;
    *///?} else {
    @Shadow private Button selectButton;
    //?}
    @Shadow private Button deleteButton;

    private long oxevybundle$featuredRevision = Long.MIN_VALUE;
    @Unique private int oxevybundle$foldersRevision = Integer.MIN_VALUE;
    @Unique private Button oxevybundle$sortButton;

    protected MixinJoinMultiplayerScreen(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void oxevybundle$initializeFeaturedServers(CallbackInfo ci) {
        FeaturedServers.warmUp();
        oxevybundle$refreshFeaturedServers();

        oxevybundle$sortButton = addRenderableWidget(Button.builder(Component.empty(), button -> {
            ServerFolders.cycleSort();
            oxevybundle$labelSortButton();
            oxevybundle$fitSortButton();
            oxevybundle$refreshFeaturedServers();
        }).build());
        oxevybundle$labelSortButton();
        oxevybundle$fitSortButton();
    }

    @Inject(method = "repositionElements", at = @At("RETURN"))
    private void oxevybundle$refitSortButton(CallbackInfo ci) {
        oxevybundle$fitSortButton();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void oxevybundle$refreshFeaturedServersWhenChanged(CallbackInfo ci) {
        if (FeaturedServers.revision() != oxevybundle$featuredRevision || ServerFolders.revision() != oxevybundle$foldersRevision) {
            oxevybundle$refreshFeaturedServers();
            if (oxevybundle$sortButton != null) {
                oxevybundle$labelSortButton();
                oxevybundle$fitSortButton();
            }
        }
    }

    @Inject(method = "deleteCallback", at = @At("HEAD"))
    private void oxevybundle$demoteDeletedFeaturedServer(boolean result, CallbackInfo ci) {
        if (!result || serverSelectionList == null) return;
        if (serverSelectionList.getSelected() instanceof ServerSelectionList.OnlineServerEntry entry) {
            FeaturedServers.dismissMultiplayerByAddress(entry.getServerData().ip);
            if (FeaturedServerRowRegistry.get(entry) == null) oxevybundle$forgetFolder(entry);
        }
    }

    @Unique
    private void oxevybundle$forgetFolder(ServerSelectionList.OnlineServerEntry entry) {
        var data = entry.getServerData();
        var address = FeaturedServerModelsKt.normalizeServerAddress(data.ip);
        var servers = ((JoinMultiplayerScreen) (Object) this).getServers();
        for (int index = 0; index < servers.size(); index++) {
            var other = servers.get(index);
            if (other != data && FeaturedServerModelsKt.normalizeServerAddress(other.ip).equals(address)) return;
        }
        ServerFolders.forget(data.ip);
    }

    @Unique
    private void oxevybundle$fitSortButton() {
        if (oxevybundle$sortButton == null || editButton == null) return;
        var row = new ArrayList<AbstractWidget>();
        for (var child : children()) {
            if (child instanceof Button button && button != oxevybundle$sortButton && button.getY() == editButton.getY()) row.add(button);
        }
        if (row.isEmpty()) return;
        row.sort(Comparator.comparingInt(AbstractWidget::getX));
        row.add(row.size() - 1, oxevybundle$sortButton);

        int labelWidth = 0;
        for (var button : row) labelWidth = Math.max(labelWidth, this.font.width(button.getMessage()) + LABEL_PADDING);
        int gaps = BUTTON_GAP * (row.size() - 1);
        int width = Math.max((BUTTON_ROW_WIDTH - gaps) / row.size(), Math.min(labelWidth, VANILLA_BUTTON_WIDTH));
        width = Math.min(width, (this.width - 2 * SCREEN_MARGIN - gaps) / row.size());
        int x = this.width / 2 - (width * row.size() + gaps) / 2;
        for (var button : row) {
            button.setWidth(width);
            button.setPosition(x, editButton.getY());
            x += width + BUTTON_GAP;
        }
    }

    @Unique
    private void oxevybundle$labelSortButton() {
        var mode = switch (ServerFolders.sort()) {
            case CUSTOM -> Component.translatable("oxevybundle.serverSort.custom");
            case A_Z -> Component.literal("A-Z");
            case Z_A -> Component.literal("Z-A");
        };
        oxevybundle$sortButton.setMessage(Component.literal("\u21C5 ").append(mode));
        oxevybundle$sortButton.setTooltip(Tooltip.create(Component.translatable("oxevybundle.serverSort", mode)));
    }

    @Inject(method = "onSelectedChange", at = @At("RETURN"))
    private void oxevybundle$disableRemoteRowEditing(CallbackInfo ci) {
        if (serverSelectionList == null) return;
        var row = FeaturedServerRowRegistry.get(serverSelectionList.getSelected());
        if (row == null) return;
        if (editButton != null) editButton.active = false;
        if (deleteButton != null) deleteButton.active = !row.header();
        //? if >= 26.3 {
        /*if (joinButton != null) joinButton.active = !row.header();
        *///?} else {
        if (selectButton != null) selectButton.active = !row.header();
        //?}
    }

    private void oxevybundle$refreshFeaturedServers() {
        oxevybundle$featuredRevision = FeaturedServers.revision();
        oxevybundle$foldersRevision = ServerFolders.revision();
        if (serverSelectionList instanceof FeaturedServerListAccess access) {
            access.oxevybundle$rebuildFeaturedServers();
        }
    }
}
