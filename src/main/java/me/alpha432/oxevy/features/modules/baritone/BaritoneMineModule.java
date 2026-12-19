package me.alpha432.oxevy.features.modules.baritone;

import baritone.api.BaritoneAPI;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;

public class BaritoneMineModule extends Module {
    private final Setting<String> block = str("Block", "diamond_ore");

    public BaritoneMineModule() {
        super("Baritone Mine", "Automatically mine the configured block with Baritone", Category.BARITONE);
    }

    @Override
    public void onEnable() {
        BaritoneAPI.getProvider().getPrimaryBaritone().getMineProcess().mineByName(block.getValue());
    }

    @Override
    public void onDisable() {
        BaritoneAPI.getProvider().getPrimaryBaritone().getMineProcess().cancel();
    }
}
