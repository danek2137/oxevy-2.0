package me.alpha432.oxevy.features.modules.baritone;

import baritone.api.BaritoneAPI;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

public class BaritoneFollowModule extends Module {
    private final Setting<Integer> radius = num("Radius", 24, 4, 128);

    public BaritoneFollowModule() {
        super("Baritone Follow", "Follow nearby entities with Baritone pathfinding", Category.BARITONE);
    }

    @Override
    public void onEnable() {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        BaritoneAPI.getProvider().getPrimaryBaritone().getFollowProcess().follow(entity ->
            entity != player && entity.distanceTo(player) <= radius.getValue());
    }

    @Override
    public void onDisable() {
        BaritoneAPI.getProvider().getPrimaryBaritone().getFollowProcess().cancel();
    }
}
