package me.alpha432.oxevy.features.modules.movement;

import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.mojang.blaze3d.platform.InputConstants;

public class HighJumpModule extends Module {
    public final Setting<Float> height = num("Height", 1.5f, 1.0f, 10.0f);
    public final Setting<Boolean> onlyOnGround = bool("OnlyOnGround", true);

    public HighJumpModule() {
        super("HighJump", "Jump higher", Category.MOVEMENT);
    }

    //? if >= 26.3 {
    /*private static boolean keyDown(int key) { return InputConstants.isKeyDown(key); }
    *///?} else {
    private static boolean keyDown(int key) { return InputConstants.isKeyDown(mc.getWindow(), key); }
    //?}

    @Override
    public void onTick() {
        if (nullCheck()) return;
        if (onlyOnGround.getValue() && !mc.player.onGround()) return;
        boolean jumping = keyDown(InputConstants.KEY_SPACE);
        if (jumping) {
            mc.player.getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(height.getValue());
        }
    }
}