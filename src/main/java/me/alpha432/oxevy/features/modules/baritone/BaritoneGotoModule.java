package me.alpha432.oxevy.features.modules.baritone;

import baritone.api.BaritoneAPI;
import baritone.api.pathing.goals.GoalXZ;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;

public class BaritoneGotoModule extends Module {
    private final Setting<Integer> x = num("X", 0, -30_000_000, 30_000_000);
    private final Setting<Integer> z = num("Z", 0, -30_000_000, 30_000_000);

    public BaritoneGotoModule() {
        super("Baritone Goto", "Pathfind to the configured X/Z coordinates using Baritone", Category.BARITONE);
    }

    @Override
    public void onEnable() {
        BaritoneAPI.getProvider().getPrimaryBaritone().getCustomGoalProcess()
            .setGoalAndPath(new GoalXZ(x.getValue(), z.getValue()));
    }

    @Override
    public void onDisable() {
        BaritoneAPI.getProvider().getPrimaryBaritone().getPathingBehavior().cancelEverything();
    }
}
