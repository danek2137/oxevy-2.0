package me.alpha432.oxevy.features.modules.baritone;

import baritone.api.BaritoneAPI;
import me.alpha432.oxevy.features.modules.Module;

public class BaritoneStopModule extends Module {
    public BaritoneStopModule() {
        super("Baritone Stop", "Cancel every active Baritone task", Category.BARITONE);
    }

    @Override
    public void onEnable() {
        var baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
        baritone.getPathingBehavior().cancelEverything();
        baritone.getFollowProcess().cancel();
        baritone.getMineProcess().cancel();
        disable();
    }
}
