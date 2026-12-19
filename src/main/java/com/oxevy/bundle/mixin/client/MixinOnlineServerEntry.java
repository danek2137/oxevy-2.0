package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.network.chat.Component;
import com.oxevy.bundle.client.featured.FeaturedServerEntryAccess;
import com.oxevy.bundle.client.featured.FeaturedServerListAccess;
import com.oxevy.bundle.client.featured.FeaturedServerRowRegistry;
import com.oxevy.bundle.client.featured.FeaturedServerVanillaRenderer;
import com.oxevy.bundle.client.featured.FeaturedServers;
import com.oxevy.bundle.client.featured.ServerFolders;
import com.oxevy.bundle.mixin.client.access.AbstractSelectionListAccessor;
import com.oxevy.bundle.mixin.client.access.JoinMultiplayerScreenAccessor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

@Mixin(ServerSelectionList.OnlineServerEntry.class)
public abstract class MixinOnlineServerEntry implements FeaturedServerEntryAccess {
    //? if >= 26.3 {
    /*@Unique private static final String RENDER = "extractContent";
    *///?} else {
    @Unique private static final String RENDER = "renderContent";
    //?}

    @Shadow @Final private JoinMultiplayerScreen screen;
    @Shadow @Final private ServerData serverData;
    @Unique private FeaturedServerRowRegistry.Row oxevybundle$row;

    @Override
    public FeaturedServerRowRegistry.Row oxevybundle$featuredRow() {
        return oxevybundle$row;
    }

    @Override
    public void oxevybundle$setFeaturedRow(FeaturedServerRowRegistry.Row row) {
        oxevybundle$row = row;
    }

    @Inject(
        //? if >= 26.3 {
        /*method = "extractContent",
        *///?} else {
        method = "renderContent",
        //?}
        at = @At("HEAD"), cancellable = true
    )
    private void oxevybundle$beforeRender(
        //? if >= 26.3 {
        /*GuiGraphicsExtractor graphics,
        *///?} else {
        GuiGraphics graphics,
        //?}
        int mouseX, int mouseY, boolean hovered, float tickDelta, CallbackInfo ci
    ) {
        var self = (ServerSelectionList.OnlineServerEntry) (Object) this;
        var row = FeaturedServerRowRegistry.get(this);
        if (row == null) return;
        // 26.3: FeaturedServerVanillaRenderer has no GuiGraphicsExtractor overload in this tree yet.
        //? if < 26.3 {
        FeaturedServerVanillaRenderer.before(graphics, row, self.getX(), self.getY(), self.getWidth(), self.getHeight(), mouseX, mouseY);
        //?}
        if (row.header()) ci.cancel();
    }

    @Inject(
        //? if >= 26.3 {
        /*method = "extractContent",
        *///?} else {
        method = "renderContent",
        //?}
        at = @At("RETURN")
    )
    private void oxevybundle$afterRender(
        //? if >= 26.3 {
        /*GuiGraphicsExtractor graphics,
        *///?} else {
        GuiGraphics graphics,
        //?}
        int mouseX, int mouseY, boolean hovered, float tickDelta, CallbackInfo ci
    ) {
        var row = FeaturedServerRowRegistry.get(this);
        //? if < 26.3 {
        if (row != null) FeaturedServerVanillaRenderer.after(graphics, row, mouseX, mouseY);
        //?}
    }

    @ModifyVariable(method = RENDER, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean oxevybundle$hideVanillaControls(boolean hovered) {
        var row = FeaturedServerRowRegistry.get(this);
        return (row == null || !row.header()) && hovered;
    }

    @ModifyExpressionValue(
        method = RENDER,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ServerList;size()I")
    )
    private int oxevybundle$includePromotedControls(int savedServerCount) {
        return controlServerCount(savedServerCount);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$mouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        var row = FeaturedServerRowRegistry.get(this);
        if (row == null) return;
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            cir.setReturnValue(false);
            return;
        }
        if (handleSpecialClick(row, event.x(), event.y())) {
            cir.setReturnValue(true);
            return;
        }
        row.list().setSelected((ServerSelectionList.OnlineServerEntry) (Object) this);
        if (doubleClick) row.screen().join(row.data());
        cir.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$keyPressed(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        var row = FeaturedServerRowRegistry.get(this);
        if (row == null) return;
        if (!row.header() && event.isSelection()) {
            row.screen().join(row.data());
            cir.setReturnValue(true);
        } else {
            cir.setReturnValue(false);
        }
    }

    @WrapOperation(
        method = {RENDER, "keyPressed", "mouseClicked"},
        at = @At(value = "INVOKE", target = "Ljava/util/List;indexOf(Ljava/lang/Object;)I")
    )
    private int oxevybundle$folderIndex(List<?> children, Object entry, Operation<Integer> original) {
        return oxevybundle$mapIndex(original.call(children, entry));
    }

    @WrapOperation(
        method = {RENDER, "keyPressed", "mouseClicked"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ServerList;size()I")
    )
    private int oxevybundle$folderSize(ServerList servers, Operation<Integer> original) {
        return oxevybundle$mapSize(original.call(servers));
    }

    // 26.3 dropped OnlineServerEntry.swap; folder drag reordering is skipped there.
    //? if < 26.3 {
    @Inject(method = "swap", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$swapInFolder(int from, int to, CallbackInfo ci) {
        if (FeaturedServerRowRegistry.get(this) != null || ServerFolders.sort() != ServerFolders.Sort.CUSTOM) return;
        var group = oxevybundle$folderGroup();
        if (from < 0 || from >= group.size() || to < 0 || to >= group.size()) return;
        var servers = screen.getServers();
        var neighbor = servers.get(group.get(to));
        servers.swap(group.get(from), group.get(to));
        ((FeaturedServerListAccess) ((JoinMultiplayerScreenAccessor) screen).oxevybundle$serverSelectionList()).oxevybundle$moveSavedRow((ServerSelectionList.OnlineServerEntry) (Object) this, neighbor);
        ci.cancel();
    }
    //?}

    @Unique
    private int oxevybundle$mapIndex(int index) {
        if (FeaturedServerRowRegistry.get(this) != null || index < 0) return index;
        if (ServerFolders.sort() != ServerFolders.Sort.CUSTOM) return 0;
        var servers = screen.getServers();
        var group = oxevybundle$folderGroup();
        for (int position = 0; position < group.size(); position++) {
            if (servers.get(group.get(position)) == serverData) return position;
        }
        return index;
    }

    @Unique
    private int oxevybundle$mapSize(int size) {
        if (FeaturedServerRowRegistry.get(this) != null) return size;
        if (ServerFolders.sort() != ServerFolders.Sort.CUSTOM) return 1;
        return oxevybundle$folderGroup().size();
    }

    @Unique
    private List<Integer> oxevybundle$folderGroup() {
        var servers = screen.getServers();
        var folder = ServerFolders.folderOf(serverData.ip);
        var group = new ArrayList<Integer>();
        for (int index = 0; index < servers.size(); index++) {
            if (Objects.equals(ServerFolders.folderOf(servers.get(index).ip), folder)) group.add(index);
        }
        return group;
    }

    @Inject(method = "updateServerList", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$neverPersistRemoteServer(CallbackInfo ci) {
        if (FeaturedServerRowRegistry.get(this) != null) ci.cancel();
    }

    @Inject(method = "getNarration", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$headerNarration(CallbackInfoReturnable<Component> cir) {
        var row = FeaturedServerRowRegistry.get(this);
        if (row != null && row.header()) {
            cir.setReturnValue(row.folder() == null
                ? Component.translatable("oxevybundle.featured.sponsored")
                : Component.literal(row.folder()));
        }
    }

    private boolean handleSpecialClick(FeaturedServerRowRegistry.Row row, double mouseX, double mouseY) {
        if (row.header()) {
            if (row.folder() != null) {
                int move = FeaturedServerVanillaRenderer.folderArrowHit(row, mouseX);
                if (move != 0) ServerFolders.moveFolder(row.folder(), move, FeaturedServerRowRegistry.folders(row.list()));
                else ServerFolders.toggle(row.folder());
                ((FeaturedServerListAccess) row.list()).oxevybundle$rebuildFeaturedServers();
            }
            return true;
        }
        if (row.dismissHit(mouseX, mouseY)) {
            var campaign = row.server().getFeatured();
            if (campaign != null) {
                if (row.promoted()) FeaturedServers.dismissMultiplayer(campaign.getCampaignId());
                else FeaturedServers.restoreMultiplayer(campaign.getCampaignId());
            }
            ((FeaturedServerListAccess) row.list()).oxevybundle$rebuildFeaturedServers();
            return true;
        }
        int iconX = row.x();
        int iconY = row.y();
        iconX += 2;
        iconY += 2;
        int relativeX = (int) Math.floor(mouseX) - iconX;
        int relativeY = (int) Math.floor(mouseY) - iconY;
        if (relativeX < 0 || relativeX >= 32 || relativeY < 0 || relativeY >= 32) return false;

        var access = (FeaturedServerListAccess) row.list();
        if (relativeX >= 16) {
            access.oxevybundle$saveFeaturedServer(row, 0);
            row.screen().join(row.data());
            return true;
        }

        int index = ((AbstractSelectionListAccessor) row.list()).oxevybundle$children().indexOf(row.entry());
        int savedServerCount = controlServerCount(row.screen().getServers().size());
        if (relativeY < 16 && index > 0) {
            access.oxevybundle$saveFeaturedServer(row, -1);
            return true;
        }
        if (relativeY >= 16 && index < savedServerCount - 1) {
            access.oxevybundle$saveFeaturedServer(row, 1);
            return true;
        }
        return false;
    }

    private int controlServerCount(int savedServerCount) {
        var row = FeaturedServerRowRegistry.get(this);
        return row != null && row.promoted()
            ? savedServerCount + FeaturedServerRowRegistry.promotedCount(row.list())
            : savedServerCount;
    }
}
