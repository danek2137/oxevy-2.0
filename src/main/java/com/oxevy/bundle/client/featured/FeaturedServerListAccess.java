package com.oxevy.bundle.client.featured;

import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;

public interface FeaturedServerListAccess {
    void oxevybundle$rebuildFeaturedServers();
    void oxevybundle$saveFeaturedServer(FeaturedServerRowRegistry.Row row, int moveDirection);
    void oxevybundle$moveSavedRow(ServerSelectionList.OnlineServerEntry moved, ServerData neighbor);
}
