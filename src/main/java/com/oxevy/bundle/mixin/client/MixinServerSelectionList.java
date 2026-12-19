package com.oxevy.bundle.mixin.client;

import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import com.oxevy.bundle.client.featured.FeaturedServer;
import com.oxevy.bundle.client.featured.FeaturedServerListAccess;
import com.oxevy.bundle.client.featured.FeaturedServerModelsKt;
import com.oxevy.bundle.client.featured.FeaturedServerRowRegistry;
import com.oxevy.bundle.client.featured.FeaturedServers;
import com.oxevy.bundle.client.featured.ServerFolders;
import com.oxevy.bundle.mixin.client.access.AbstractSelectionListAccessor;
import com.oxevy.bundle.mixin.client.access.OnlineServerEntryInvoker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;

@Mixin(ServerSelectionList.class)
public abstract class MixinServerSelectionList implements FeaturedServerListAccess {
    private static final int OXEVYBUNDLE$SPONSORED_HEADER_HEIGHT = 18;

    @Shadow @Final private JoinMultiplayerScreen screen;
    @Shadow @Final private List<ServerSelectionList.OnlineServerEntry> onlineServers;
    @Shadow @Final private ServerSelectionList.Entry lanHeader;
    @Shadow @Final private List<ServerSelectionList.NetworkServerEntry> networkServers;

    @Inject(method = "refreshEntries", at = @At("HEAD"))
    private void oxevybundle$releaseFeaturedEntries(CallbackInfo ci) {
        FeaturedServerRowRegistry.release((ServerSelectionList) (Object) this);
    }

    @Inject(method = "refreshEntries", at = @At("RETURN"))
    private void oxevybundle$appendFeaturedEntries(CallbackInfo ci) {
        oxevybundle$rebuildFeaturedServers();
    }

    @Override
    public void oxevybundle$saveFeaturedServer(FeaturedServerRowRegistry.Row row, int moveDirection) {
        var servers = screen.getServers();
        var address = FeaturedServerModelsKt.normalizeServerAddress(row.data().ip);
        boolean alreadySaved = false;
        for (int index = 0; index < servers.size(); index++) {
            if (FeaturedServerModelsKt.normalizeServerAddress(servers.get(index).ip).equals(address)) {
                alreadySaved = true;
                break;
            }
        }

        if (!alreadySaved) {
            int previousSize = servers.size();
            servers.add(row.data(), false);
            int targetIndex = row.promoted() ? 0 : previousSize;
            if (moveDirection > 0 && targetIndex < previousSize) targetIndex++;
            if (moveDirection < 0 && targetIndex > 0) targetIndex--;
            for (int index = previousSize; index > targetIndex; index--) {
                servers.swap(index, index - 1);
            }
            servers.save();
        }

        var self = (ServerSelectionList) (Object) this;
        self.updateOnlineServers(servers);
        for (var entry : onlineServers) {
            if (FeaturedServerModelsKt.normalizeServerAddress(entry.getServerData().ip).equals(address)) {
                self.setSelected(entry);
                break;
            }
        }
    }

    @Override
    public void oxevybundle$moveSavedRow(ServerSelectionList.OnlineServerEntry moved, ServerData neighbor) {
        var self = (ServerSelectionList) (Object) this;
        var servers = screen.getServers();
        var position = new IdentityHashMap<ServerData, Integer>();
        for (int index = 0; index < servers.size(); index++) position.put(servers.get(index), index);
        onlineServers.sort(Comparator.comparingInt(entry -> position.getOrDefault(entry.getServerData(), Integer.MAX_VALUE)));

        var children = mutableChildren();
        int from = children.indexOf(moved);
        int to = -1;
        for (int index = 0; index < children.size(); index++) {
            if (children.get(index) instanceof ServerSelectionList.OnlineServerEntry entry
                && entry.getServerData() == neighbor
                && FeaturedServerRowRegistry.get(entry) == null) {
                to = index;
                break;
            }
        }
        if (from >= 0 && to >= 0) {
            ((AbstractSelectionListAccessor) this).oxevybundle$swap(from, to);
            self.setSelected(moved);
            return;
        }
        oxevybundle$rebuildFeaturedServers();
        if (mutableChildren().contains(moved)) self.setSelected(moved);
    }

    @Override
    public void oxevybundle$rebuildFeaturedServers() {
        var self = (ServerSelectionList) (Object) this;
        if (FeaturedServerRowRegistry.get(self.getSelected()) != null) self.setSelected(null);
        FeaturedServerRowRegistry.release(self);

        long now = System.currentTimeMillis();
        var snapshot = FeaturedServers.snapshot();
        var promoted = snapshot.featuredServers(now);
        var sponsored = snapshot.sponsoredServers(now);
        var savedByAddress = new HashMap<String, ServerData>();
        for (var entry : onlineServers) {
            savedByAddress.putIfAbsent(
                FeaturedServerModelsKt.normalizeServerAddress(entry.getServerData().ip),
                entry.getServerData()
            );
        }
        mutableChildren().clear();
        for (var server : promoted) {
            if (!savedByAddress.containsKey(FeaturedServerModelsKt.normalizeServerAddress(server.getAddress()))) {
                addRemote(server, true);
            }
        }
        var groups = new ArrayList<>(ServerFolders.layout(
            onlineServers,
            entry -> entry.getServerData().ip,
            entry -> entry.getServerData().name
        ));
        groups.sort(Comparator.comparingInt(group -> group.folder == null ? 0 : 1));
        for (var group : groups) {
            if (group.folder != null) addFolderHeader(group.folder);
            if (group.folder == null || !ServerFolders.isCollapsed(group.folder)) {
                for (var entry : group.items) add(entry);
            }
        }
        add(lanHeader);
        for (var entry : networkServers) add(entry);

        boolean hasUnsavedSponsored = sponsored.stream().anyMatch(server ->
            !savedByAddress.containsKey(FeaturedServerModelsKt.normalizeServerAddress(server.getAddress()))
        );
        if (hasUnsavedSponsored) {
            addHeader();
            for (var server : sponsored) {
                if (!savedByAddress.containsKey(FeaturedServerModelsKt.normalizeServerAddress(server.getAddress()))) {
                    addRemote(server, false);
                }
            }
        }
        if (self.getSelected() != null && !mutableChildren().contains(self.getSelected())) self.setSelected(null);
    }

    private void addRemote(FeaturedServer server, boolean promoted) {
        var data = new ServerData(server.getName(), server.getAddress(), ServerData.Type.OTHER);
        var self = (ServerSelectionList) (Object) this;
        var entry = OnlineServerEntryInvoker.oxevybundle$create(self, screen, data);
        FeaturedServerRowRegistry.register(entry, self, screen, data, server, promoted, false);
        add(entry);
    }

    private void addFolderHeader(String folder) {
        var data = new ServerData(folder, "0.0.0.0", ServerData.Type.OTHER);
        var self = (ServerSelectionList) (Object) this;
        var entry = OnlineServerEntryInvoker.oxevybundle$create(self, screen, data);
        FeaturedServerRowRegistry.registerFolder(entry, self, screen, data, folder);
        add(entry, true);
    }

    private void addHeader() {
        var data = new ServerData("Sponsored", "0.0.0.0", ServerData.Type.OTHER);
        var self = (ServerSelectionList) (Object) this;
        var entry = OnlineServerEntryInvoker.oxevybundle$create(self, screen, data);
        FeaturedServerRowRegistry.register(entry, self, screen, data, null, false, true);
        add(entry, true);
    }

    private void add(ServerSelectionList.Entry entry) {
        add(entry, false);
    }

    private void add(ServerSelectionList.Entry entry, boolean sponsoredHeader) {
        var self = (ServerSelectionList) (Object) this;
        entry.setX(self.getRowLeft());
        entry.setWidth(self.getRowWidth());
        entry.setY(self.getNextY());
        entry.setHeight(
            sponsoredHeader
                ? OXEVYBUNDLE$SPONSORED_HEADER_HEIGHT
                : ((AbstractSelectionListAccessor) this).oxevybundle$entryHeight()
        );
        mutableChildren().add(entry);
    }

    @SuppressWarnings("unchecked")
    private List<ServerSelectionList.Entry> mutableChildren() {
        return (List<ServerSelectionList.Entry>) (List<?>) ((AbstractSelectionListAccessor) this).oxevybundle$children();
    }
}
